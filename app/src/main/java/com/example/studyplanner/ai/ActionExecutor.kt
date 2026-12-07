package com.example.studyplanner.ai

import com.example.studyplanner.data.StudySessionDao
import com.example.studyplanner.data.SubjectDao
import com.example.studyplanner.data.TaskDao

// Starter (Loay): signature only. Aya writes the body.
class ActionExecutor(
    private val subjectDao: SubjectDao,
    private val taskDao: TaskDao,
    private val sessionDao: StudySessionDao
) {
    /** Returns one "✓ ..." or "✗ ..." line per action. */
    suspend fun execute(actions: List<AgentAction>): List<String> = TODO("Aya")
}