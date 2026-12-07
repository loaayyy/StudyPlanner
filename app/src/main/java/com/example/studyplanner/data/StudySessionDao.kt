package com.example.studyplanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {

    @Insert
    suspend fun insertAll(sessions: List<StudySession>)

    /** Removes the planned sessions from [from] onwards (used before saving a new plan). */
    @Query("DELETE FROM study_sessions WHERE startTime >= :from")
    suspend fun deleteFrom(from: Long)

    /** Sessions that have not ended yet, with their task title and subject name. */
    @Query(
        """SELECT s.id, s.startTime, s.endTime, s.note, t.title AS taskTitle, sub.name AS subjectName
           FROM study_sessions s
           JOIN tasks t ON t.id = s.taskId
           JOIN subjects sub ON sub.id = t.subjectId
           WHERE s.endTime >= :from
           ORDER BY s.startTime"""
    )
    fun getUpcoming(from: Long): Flow<List<PlanItem>>
}