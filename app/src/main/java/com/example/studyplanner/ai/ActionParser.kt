
package com.example.studyplanner.ai

import org.json.JSONObject

object ActionParser {

    fun parse(raw: String): AgentReply {
        return try {
            val jsonText = raw
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val root = JSONObject(jsonText)

            val message = root.optString("message", raw)
            val actionsJson = root.optJSONArray("actions")
                ?: return AgentReply(message, emptyList())

            val actions = mutableListOf<AgentAction>()

            for (i in 0 until actionsJson.length()) {
                val item = actionsJson.optJSONObject(i) ?: continue

                try {
                    val action = when (item.optString("type")) {

                        "ADD_SUBJECT" -> {
                            val name = item.optString("name").trim()
                            if (name.isNotEmpty()) AgentAction.AddSubject(name) else null
                        }

                        "ADD_TASK" -> {
                            val subject = item.optString("subjectName").trim()
                            val title = item.optString("title").trim()
                            val type = item.optString("taskType").trim()

                            if (subject.isNotEmpty() &&
                                title.isNotEmpty() &&
                                type.isNotEmpty() &&
                                item.has("deadline") &&
                                !item.isNull("deadline")
                            ) {
                                AgentAction.AddTask(
                                    subjectName = subject,
                                    title = title,
                                    type = type,
                                    deadline = item.getLong("deadline"),
                                    notes = item.optString("notes", "")
                                )
                            } else null
                        }

                        "UPDATE_TASK" -> {
                            val taskId = item.optInt("taskId", -1)

                            if (taskId > 0) {
                                AgentAction.UpdateTask(
                                    taskId = taskId,
                                    title = item.optNullableString("title"),
                                    type = item.optNullableString("taskType"),
                                    deadline = item.optNullableLong("deadline"),
                                    notes = item.optNullableString("notes")
                                )
                            } else null
                        }

                        "DELETE_TASK" -> {
                            val taskId = item.optInt("taskId", -1)
                            if (taskId > 0) AgentAction.DeleteTask(taskId) else null
                        }

                        "SET_DONE" -> {
                            val taskId = item.optInt("taskId", -1)

                            if (taskId > 0 && item.has("done") && !item.isNull("done")) {
                                AgentAction.SetDone(
                                    taskId = taskId,
                                    done = item.getBoolean("done")
                                )
                            } else null
                        }

                        "SAVE_PLAN" -> {
                            val sessionsJson = item.optJSONArray("sessions")
                                ?: continue

                            val sessions = mutableListOf<PlannedSession>()
                            var valid = true

                            for (j in 0 until sessionsJson.length()) {
                                val session = sessionsJson.optJSONObject(j)

                                if (session == null) {
                                    valid = false
                                    break
                                }

                                val taskId = session.optInt("taskId", -1)
                                val start = session.optNullableLong("startTime")
                                val end = session.optNullableLong("endTime")

                                if (taskId <= 0 || start == null || end == null || end <= start) {
                                    valid = false
                                    break
                                }

                                sessions.add(
                                    PlannedSession(
                                        taskId = taskId,
                                        startTime = start,
                                        endTime = end,
                                        note = session.optString("note", "")
                                    )
                                )
                            }

                            if (valid && sessions.isNotEmpty()) {
                                AgentAction.SavePlan(sessions)
                            } else null
                        }

                        else -> null
                    }

                    if (action != null) actions.add(action)

                } catch (e: Exception) {
                    // Ignore this action and continue parsing the remaining ones.
                }
            }

            AgentReply(message, actions)

        } catch (e: Exception) {
            AgentReply(raw, emptyList())
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        return if (has(key) && !isNull(key)) getString(key) else null
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        return if (has(key) && !isNull(key)) getLong(key) else null
    }
}
