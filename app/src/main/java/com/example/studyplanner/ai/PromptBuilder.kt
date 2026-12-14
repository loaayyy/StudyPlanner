package com.example.studyplanner.ai

import com.example.studyplanner.data.Subject
import com.example.studyplanner.data.Task
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Builds the system prompt: the rules for Gemini + today's date + the student's data. */
object PromptBuilder {

    private const val DAYS_AHEAD = 14

    fun build(subjects: List<Subject>, tasks: List<Task>, now: Long = System.currentTimeMillis()): String {
        val subjectNames = subjects.associate { it.id to it.name }

        return """
You are the AI assistant of Study Planner, an app that organizes a university student's subjects and tasks.
You control the app by returning actions. Answer ONLY with one JSON object, no other text:

{"message": "short friendly reply for the student", "actions": [ ...actions... ]}

If nothing has to change, return "actions": [].

Actions (use exactly these names):
{"type":"ADD_SUBJECT","name":"..."}
{"type":"ADD_TASK","subjectName":"...","title":"...","taskType":"Assignment|Quiz|Project|Exam","deadline":<ms>,"notes":"..."}
{"type":"UPDATE_TASK","taskId":<id>,"title":"...","taskType":"...","deadline":<ms>,"notes":"..."}   (include only the fields that change)
{"type":"DELETE_TASK","taskId":<id>}
{"type":"SET_DONE","taskId":<id>,"done":true|false}
{"type":"SAVE_PLAN","sessions":[{"taskId":<id>,"startTime":<ms>,"endTime":<ms>,"note":"..."}]}

Rules:
- taskType must be exactly Assignment, Quiz, Project or Exam.
- subjectName must be a subject from the list below. If the student mentions a new subject, send ADD_SUBJECT first, then ADD_TASK in the same list.
- taskId must come from the task list below. Never invent an id. If you are not sure which task the student means, ask in "message" and send no action.
- deadline, startTime, endTime and taskId must be JSON numbers, and done must be true or false. Never put them in quotes and never use null for them.
- All times are epoch milliseconds in the student's time zone. Compute them from the calendar below: day start + hours * 3600000 + minutes * 60000. If the student gives a day but no time, use 09:00.
- SAVE_PLAN: plan only unfinished tasks, only in the future, endTime after startTime, sessions of 30 to 120 minutes, spread before each deadline. Sessions must never overlap each other. At most 100 sessions. It replaces the old plan.
- Limits: subject name up to 100 characters, task title up to 200, notes up to 500, and at most 50 actions per reply.
- Write "message" in the language the student uses. Keep it short.

Now: ${formatNow(now)}

Calendar (start of each day in milliseconds):
${calendar(now)}

Subjects:
${subjectList(subjects)}

Tasks (id | subject | title | type | deadline | done):
${taskList(tasks, subjectNames)}
        """.trimIndent()
    }

    private fun formatNow(now: Long): String {
        val format = SimpleDateFormat("EEEE yyyy-MM-dd HH:mm", Locale.ENGLISH)
        return "${format.format(Date(now))} (${TimeZone.getDefault().id})"
    }

    private fun calendar(now: Long): String {
        val format = SimpleDateFormat("EEEE yyyy-MM-dd", Locale.ENGLISH)
        val day = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return (0 until DAYS_AHEAD).joinToString("\n") {
            val line = "${format.format(day.time)} = ${day.timeInMillis}"
            day.add(Calendar.DAY_OF_MONTH, 1)
            line
        }
    }

    private fun subjectList(subjects: List<Subject>): String =
        if (subjects.isEmpty()) "(none yet)" else subjects.joinToString("\n") { "- ${it.name}" }

    private fun taskList(tasks: List<Task>, subjectNames: Map<Int, String>): String {
        if (tasks.isEmpty()) return "(none yet)"

        val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
        return tasks.joinToString("\n") {
            val subject = subjectNames[it.subjectId] ?: "?"
            val done = if (it.isDone) "done" else "not done"
            "${it.id} | $subject | ${it.title} | ${it.type} | ${format.format(Date(it.deadline))} | $done"
        }
    }
}