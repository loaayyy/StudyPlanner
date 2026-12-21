
package com.example.studyplanner.ai

import org.json.JSONArray
import org.json.JSONObject

object ActionParser {

    private const val MAX_ACTIONS = 50
    private const val MAX_SESSIONS = 100
    private const val MAX_SUBJECT_NAME = 100
    private const val MAX_TITLE = 200
    private const val MAX_TYPE = 50

    fun parse(raw: String): AgentReply {
        return try {
            val jsonText = raw.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val root = JSONObject(jsonText)

            val message = if (
                root.has("message") &&
                !root.isNull("message") &&
                root.get("message") is String
            ) {
                root.getString("message")
            } else {
                raw
            }

            val actionsJson = root.optJSONArray("actions")
                ?: return AgentReply(message, emptyList())

            val actions = mutableListOf<AgentAction>()
            val limit = minOf(actionsJson.length(), MAX_ACTIONS)

            for (i in 0 until limit) {
                val item = actionsJson.optJSONObject(i) ?: continue

                try {
                    val action = parseAction(item)
                    if (action != null) actions.add(action)
                } catch (_: Exception) {
                    // Skip malformed action and continue parsing.
                }
            }

            AgentReply(message, actions)

        } catch (_: Exception) {
            AgentReply(raw, emptyList())
        }
    }

    private fun parseAction(item: JSONObject): AgentAction? {
        return when (item.optString("type")) {

            "ADD_SUBJECT" -> {
                val name = item.stringValue("name")?.trim()
                    ?: return null

                if (name.isEmpty() || name.length > MAX_SUBJECT_NAME) {
                    null
                } else {
                    AgentAction.AddSubject(name)
                }
            }

            "ADD_TASK" -> {
                val subject = item.stringValue("subjectName")?.trim()
                    ?: return null

                val title = item.stringValue("title")?.trim()
                    ?: return null

                val rawType = item.stringValue("taskType")?.trim()
                    ?: return null

                val normalizedType =
                    TaskValidation.normalizeType(rawType)
                        ?: return null

                val deadline = item.longValue("deadline")
                    ?: return null

                val notes = item.stringValue("notes") ?: ""

                if (
                    subject.isEmpty() ||
                    title.isEmpty() ||
                    title.length > MAX_TITLE ||
                    rawType.length > MAX_TYPE ||
                    notes.length > TaskValidation.MAX_NOTE ||
                    deadline <= 0L
                ) {
                    null
                } else {
                    AgentAction.AddTask(
                        subjectName = subject,
                        title = title,
                        type = normalizedType,
                        deadline = deadline,
                        notes = notes
                    )
                }
            }

            "UPDATE_TASK" -> {
                val taskId = item.intValue("taskId")
                    ?: return null

                val title = item.optionalString("title")
                val type = item.optionalString("taskType")
                val deadline = item.optionalLong("deadline")
                val notes = item.optionalString("notes")

                val normalizedType = if (type is String) {
                    TaskValidation.normalizeType(type)
                } else {
                    null
                }

                if (
                    taskId <= 0 ||
                    title == INVALID ||
                    type == INVALID ||
                    deadline == INVALID_LONG ||
                    notes == INVALID ||
                    (title == null && type == null &&
                            deadline == null && notes == null) ||
                    (title is String &&
                            (title.isBlank() || title.length > MAX_TITLE)) ||
                    (type is String &&
                            (type.isBlank() ||
                                    type.length > MAX_TYPE ||
                                    normalizedType == null)) ||
                    (deadline is Long && deadline <= 0L) ||
                    (notes is String &&
                            notes.length > TaskValidation.MAX_NOTE)
                ) {
                    null
                } else {
                    AgentAction.UpdateTask(
                        taskId = taskId,
                        title = title as String?,
                        type = normalizedType,
                        deadline = deadline as Long?,
                        notes = notes as String?
                    )
                }
            }

            "DELETE_TASK" -> {
                val taskId = item.intValue("taskId")
                    ?: return null

                if (taskId > 0) {
                    AgentAction.DeleteTask(taskId)
                } else {
                    null
                }
            }

            "SET_DONE" -> {
                val taskId = item.intValue("taskId")
                    ?: return null

                val done = item.booleanValue("done")
                    ?: return null

                if (taskId > 0) {
                    AgentAction.SetDone(taskId, done)
                } else {
                    null
                }
            }

            "SAVE_PLAN" -> parseSavePlan(item)

            else -> null
        }
    }

    private fun parseSavePlan(item: JSONObject): AgentAction? {
        val sessionsJson = item.optJSONArray("sessions")
            ?: return null

        if (
            sessionsJson.length() == 0 ||
            sessionsJson.length() > MAX_SESSIONS
        ) {
            return null
        }

        val sessions = mutableListOf<PlannedSession>()

        for (i in 0 until sessionsJson.length()) {
            val session = sessionsJson.optJSONObject(i) ?: return null

            val taskId = session.intValue("taskId") ?: return null
            val start = session.longValue("startTime") ?: return null
            val end = session.longValue("endTime") ?: return null
            val note = session.stringValue("note") ?: ""

            if (
                taskId <= 0 ||
                start <= 0L ||
                end <= start ||
                note.length > TaskValidation.MAX_NOTE
            ) {
                return null
            }

            sessions.add(
                PlannedSession(
                    taskId = taskId,
                    startTime = start,
                    endTime = end,
                    note = note
                )
            )
        }

        return AgentAction.SavePlan(sessions)
    }

    private fun JSONObject.stringValue(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return opt(key) as? String
    }

    private fun JSONObject.optionalString(key: String): Any? {
        if (!has(key) || isNull(key)) return null
        return stringValue(key) ?: INVALID
    }

    private fun JSONObject.longValue(key: String): Long? {
        if (!has(key) || isNull(key)) return null

        val value = opt(key) as? Number ?: return null
        val doubleValue = value.toDouble()

        if (
            !doubleValue.isFinite() ||
            doubleValue % 1.0 != 0.0 ||
            doubleValue < Long.MIN_VALUE.toDouble() ||
            doubleValue >= Long.MAX_VALUE.toDouble()
        ) {
            return null
        }

        return value.toLong()
    }

    private fun JSONObject.optionalLong(key: String): Any? {
        if (!has(key) || isNull(key)) return null
        return longValue(key) ?: INVALID_LONG
    }

    private fun JSONObject.intValue(key: String): Int? {
        val value = longValue(key) ?: return null

        if (value !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) {
            return null
        }

        return value.toInt()
    }

    private fun JSONObject.booleanValue(key: String): Boolean? {
        if (!has(key) || isNull(key)) return null
        return opt(key) as? Boolean
    }

    private val INVALID = Any()
    private val INVALID_LONG = Any()
}
