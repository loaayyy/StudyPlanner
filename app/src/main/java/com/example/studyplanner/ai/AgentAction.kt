package com.example.studyplanner.ai

// Starter (Loay): the shared classes from the plan, Section 3.2. Owner: Aya.

/** One thing the AI asks the app to do. */
sealed class AgentAction {
    data class AddSubject(val name: String) : AgentAction()
    data class AddTask(
        val subjectName: String,
        val title: String,
        val type: String,
        val deadline: Long,
        val notes: String
    ) : AgentAction()
    data class UpdateTask(
        val taskId: Int,
        val title: String?,
        val type: String?,
        val deadline: Long?,
        val notes: String?
    ) : AgentAction()
    data class DeleteTask(val taskId: Int) : AgentAction()
    data class SetDone(val taskId: Int, val done: Boolean) : AgentAction()
    data class SavePlan(val sessions: List<PlannedSession>) : AgentAction()
}

data class PlannedSession(val taskId: Int, val startTime: Long, val endTime: Long, val note: String)

/** Gemini's answer after parsing: the text for the user + the actions to run. */
data class AgentReply(val message: String, val actions: List<AgentAction>)