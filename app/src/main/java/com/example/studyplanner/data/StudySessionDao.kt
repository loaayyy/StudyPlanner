
package com.example.studyplanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {

    @Insert
    suspend fun insertAll(sessions: List<StudySession>)

    /**
     * Removes planned sessions from the given time onwards.
     */
    @Query("DELETE FROM study_sessions WHERE startTime >= :from")
    suspend fun deleteFrom(from: Long)

    /**
     * Replaces upcoming sessions atomically.
     * If inserting the new sessions fails, deletion is rolled back.
     */
    @Transaction
    suspend fun replaceFrom(
        from: Long,
        sessions: List<StudySession>
    ) {
        deleteFrom(from)
        insertAll(sessions)
    }

    /**
     * Sessions that have not ended yet, with task and subject names.
     */
    @Query(
        """
        SELECT s.id, s.startTime, s.endTime, s.note,
               t.title AS taskTitle, sub.name AS subjectName
        FROM study_sessions s
        JOIN tasks t ON t.id = s.taskId
        JOIN subjects sub ON sub.id = t.subjectId
        WHERE s.endTime >= :from
        ORDER BY s.startTime
        """
    )
    fun getUpcoming(from: Long): Flow<List<PlanItem>>
}
