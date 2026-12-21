
package com.example.studyplanner.ai

import com.example.studyplanner.data.Subject
import com.example.studyplanner.data.Task
import com.example.studyplanner.data.StudySession
import com.example.studyplanner.data.SubjectDao
import com.example.studyplanner.data.TaskDao
import com.example.studyplanner.data.StudySessionDao
import kotlinx.coroutines.CancellationException

class ActionExecutor(
    private val subjectDao: SubjectDao,
    private val taskDao: TaskDao,
    private val sessionDao: StudySessionDao
) {

    /**
     * Executes each action independently.
     * Returns one success or failure message per action.
     */
    suspend fun execute(actions: List<AgentAction>): List<String> {

        return actions.map { action ->

            try {
                when (action) {

                    // 1. Add Subject
                    is AgentAction.AddSubject -> {
                        val name = action.name.trim()

                        when {
                            name.isEmpty() ->
                                "✗ Subject name cannot be empty"

                            name.length > 100 ->
                                "✗ Subject name is too long"

                            subjectDao.getByName(name) != null ->
                                "✗ Subject already exists: $name"

                            else -> {
                                subjectDao.insert(Subject(name = name))
                                "✓ Added subject: $name"
                            }
                        }
                    }

                    // 2. Add Task
                    is AgentAction.AddTask -> {
                        val subjectName = action.subjectName.trim()
                        val title = action.title.trim()
                        val rawType = action.type.trim()
                        val normalizedType =
                            TaskValidation.normalizeType(rawType)

                        when {
                            subjectName.isEmpty() ->
                                "✗ Invalid subject name"

                            title.isEmpty() ->
                                "✗ Task title cannot be empty"

                            title.length > 200 ->
                                "✗ Task title is too long"

                            rawType.isEmpty() ->
                                "✗ Task type cannot be empty"

                            rawType.length > 50 ->
                                "✗ Task type is too long"

                            normalizedType == null ->
                                "✗ Invalid task type"

                            action.notes.length > TaskValidation.MAX_NOTE ->
                                "✗ Task notes are too long"

                            action.deadline <= 0L ->
                                "✗ Invalid task deadline"

                            else -> {
                                val subject =
                                    subjectDao.getByName(subjectName)

                                if (subject == null) {
                                    "✗ Subject not found: $subjectName"
                                } else {
                                    val task = Task(
                                        subjectId = subject.id,
                                        title = title,
                                        type = normalizedType,
                                        deadline = action.deadline,
                                        notes = action.notes.trim()
                                    )

                                    taskDao.insert(task)
                                    "✓ Added task: $title"
                                }
                            }
                        }
                    }

                    // 3. Update Task
                    is AgentAction.UpdateTask -> {
                        val normalizedType = action.type?.let {
                            TaskValidation.normalizeType(it)
                        }

                        when {
                            action.taskId <= 0 ->
                                "✗ Invalid task ID"

                            action.title != null &&
                                    action.title.isBlank() ->
                                "✗ Task title cannot be empty"

                            action.title != null &&
                                    action.title.length > 200 ->
                                "✗ Task title is too long"

                            action.type != null &&
                                    action.type.isBlank() ->
                                "✗ Task type cannot be empty"

                            action.type != null &&
                                    action.type.length > 50 ->
                                "✗ Task type is too long"

                            action.type != null &&
                                    normalizedType == null ->
                                "✗ Invalid task type"

                            action.notes != null &&
                                    action.notes.length > TaskValidation.MAX_NOTE ->
                                "✗ Task notes are too long"

                            action.deadline != null &&
                                    action.deadline <= 0L ->
                                "✗ Invalid task deadline"

                            action.title == null &&
                                    action.type == null &&
                                    action.deadline == null &&
                                    action.notes == null ->
                                "✗ No fields provided to update task"

                            else -> {
                                val existingTask =
                                    taskDao.getById(action.taskId)

                                if (existingTask == null) {
                                    "✗ Task not found: ${action.taskId}"
                                } else {
                                    val updatedTask = existingTask.copy(
                                        title = action.title?.trim()
                                            ?: existingTask.title,

                                        type = normalizedType
                                            ?: existingTask.type,

                                        deadline = action.deadline
                                            ?: existingTask.deadline,

                                        notes = action.notes?.trim()
                                            ?: existingTask.notes
                                    )

                                    taskDao.update(updatedTask)
                                    "✓ Updated task: ${action.taskId}"
                                }
                            }
                        }
                    }

                    // 4. Delete Task
                    is AgentAction.DeleteTask -> {
                        when {
                            action.taskId <= 0 ->
                                "✗ Invalid task ID"

                            else -> {
                                val task =
                                    taskDao.getById(action.taskId)

                                if (task == null) {
                                    "✗ Task not found: ${action.taskId}"
                                } else {
                                    taskDao.delete(task)
                                    "✓ Deleted task: ${action.taskId}"
                                }
                            }
                        }
                    }

                    // 5. Set Task Completion Status
                    is AgentAction.SetDone -> {
                        when {
                            action.taskId <= 0 ->
                                "✗ Invalid task ID"

                            else -> {
                                val task =
                                    taskDao.getById(action.taskId)

                                if (task == null) {
                                    "✗ Task not found: ${action.taskId}"
                                } else {
                                    taskDao.update(
                                        task.copy(isDone = action.done)
                                    )

                                    if (action.done) {
                                        "✓ Marked task ${action.taskId} as done"
                                    } else {
                                        "✓ Marked task ${action.taskId} as not done"
                                    }
                                }
                            }
                        }
                    }

                    // 6. Save Study Plan
                    is AgentAction.SavePlan -> {
                        when {
                            action.sessions.isEmpty() ->
                                "✗ Cannot save an empty study plan"

                            action.sessions.any {
                                it.taskId <= 0 ||
                                        it.startTime <= 0L ||
                                        it.endTime <= it.startTime
                            } ->
                                "✗ Invalid study session data"

                            action.sessions.any {
                                it.note.length > TaskValidation.MAX_NOTE
                            } ->
                                "✗ Study session note is too long"

                            action.sessions.sortedBy { it.startTime }
                                .zipWithNext()
                                .any { (first, second) ->
                                    second.startTime < first.endTime
                                } ->
                                "✗ Study sessions cannot overlap"

                            else -> {
                                val missingTask =
                                    action.sessions.firstOrNull {
                                        taskDao.getById(it.taskId) == null
                                    }

                                if (missingTask != null) {
                                    "✗ Task not found: ${missingTask.taskId}"
                                } else {
                                    val sessions =
                                        action.sessions.map { planned ->
                                            StudySession(
                                                taskId = planned.taskId,
                                                startTime = planned.startTime,
                                                endTime = planned.endTime,
                                                note = planned.note.trim()
                                            )
                                        }

                                    sessionDao.replaceFrom(
                                        System.currentTimeMillis(),
                                        sessions
                                    )

                                    "✓ Saved study plan (${sessions.size} sessions)"
                                }
                            }
                        }
                    }
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "✗ ${e.message ?: "Could not execute action"}"
            }
        }
    }
}
