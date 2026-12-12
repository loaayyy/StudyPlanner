
package com.example.studyplanner.ai

import com.example.studyplanner.data.Subject
import com.example.studyplanner.data.Task
import com.example.studyplanner.data.StudySession
import com.example.studyplanner.data.SubjectDao
import com.example.studyplanner.data.TaskDao
import com.example.studyplanner.data.StudySessionDao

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

                        if (name.isEmpty()) {
                            "✗ Subject name cannot be empty"
                        } else {
                            val existing = subjectDao.getByName(name)

                            if (existing != null) {
                                "✗ Subject already exists: $name"
                            } else {
                                subjectDao.insert(Subject(name = name))
                                "✓ Added subject: $name"
                            }
                        }
                    }

                    // 2. Add Task
                    is AgentAction.AddTask -> {
                        val subject = subjectDao.getByName(
                            action.subjectName.trim()
                        )

                        if (subject == null) {
                            "✗ Subject not found: ${action.subjectName}"
                        } else {
                            val task = Task(
                                subjectId = subject.id,
                                title = action.title,
                                type = action.type,
                                deadline = action.deadline,
                                notes = action.notes
                            )

                            taskDao.insert(task)
                            "✓ Added task: ${action.title}"
                        }
                    }

                    // 3. Update Task
                    is AgentAction.UpdateTask -> {
                        val existingTask = taskDao.getById(action.taskId)

                        if (existingTask == null) {
                            "✗ Task not found: ${action.taskId}"
                        } else if (
                            action.title == null &&
                            action.type == null &&
                            action.deadline == null &&
                            action.notes == null
                        ) {
                            "✗ No fields provided to update task"
                        } else {
                            val updatedTask = existingTask.copy(
                                title = action.title ?: existingTask.title,
                                type = action.type ?: existingTask.type,
                                deadline = action.deadline ?: existingTask.deadline,
                                notes = action.notes ?: existingTask.notes
                            )

                            taskDao.update(updatedTask)
                            "✓ Updated task: ${action.taskId}"
                        }
                    }

                    // 4. Delete Task
                    is AgentAction.DeleteTask -> {
                        val task = taskDao.getById(action.taskId)

                        if (task == null) {
                            "✗ Task not found: ${action.taskId}"
                        } else {
                            taskDao.delete(task)
                            "✓ Deleted task: ${action.taskId}"
                        }
                    }

                    // 5. Set Task Completion Status
                    is AgentAction.SetDone -> {
                        val task = taskDao.getById(action.taskId)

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

                    // 6. Save Study Plan
                    is AgentAction.SavePlan -> {
                        if (action.sessions.isEmpty()) {
                            "✗ Cannot save an empty study plan"
                        } else {
                            val missingTask = action.sessions.firstOrNull {
                                taskDao.getById(it.taskId) == null
                            }

                            if (missingTask != null) {
                                "✗ Task not found: ${missingTask.taskId}"
                            } else {
                                val sessions = action.sessions.map { planned ->
                                    StudySession(
                                        taskId = planned.taskId,
                                        startTime = planned.startTime,
                                        endTime = planned.endTime,
                                        note = planned.note
                                    )
                                }

                                // Replace upcoming sessions with the new plan.
                                sessionDao.deleteFrom(
                                    System.currentTimeMillis()
                                )

                                sessionDao.insertAll(sessions)

                                "✓ Saved study plan (${sessions.size} sessions)"
                            }
                        }
                    }
                }

            } catch (e: Exception) {
                "✗ ${e.message ?: "Could not execute action"}"
            }
        }
    }
}
