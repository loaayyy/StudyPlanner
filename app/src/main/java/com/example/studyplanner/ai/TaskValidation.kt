
package com.example.studyplanner.ai

object TaskValidation {

    const val MAX_NOTE = 500

    private val allowedTypes = mapOf(
        "assignment" to "Assignment",
        "quiz" to "Quiz",
        "project" to "Project",
        "exam" to "Exam"
    )

    fun normalizeType(type: String): String? {
        return allowedTypes[type.trim().lowercase()]
    }
}
