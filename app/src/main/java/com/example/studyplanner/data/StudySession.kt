package com.example.studyplanner.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One study session from the AI study plan, linked to a task. */
@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE   // deleting a task deletes its sessions
        )
    ],
    indices = [Index("taskId")]
)
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val taskId: Int,
    val startTime: Long,   // milliseconds ("start"/"end" are avoided: END is an SQL keyword)
    val endTime: Long,
    val note: String = ""
)

/** One row of the Study Plan screen: a JOIN of study_sessions + tasks + subjects. */
data class PlanItem(
    val id: Int,
    val startTime: Long,
    val endTime: Long,
    val note: String,
    val taskTitle: String,
    val subjectName: String
)