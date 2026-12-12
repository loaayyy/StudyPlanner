
package com.example.studyplanner

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studyplanner.data.AppDatabase
import com.example.studyplanner.data.StudySession
import com.example.studyplanner.data.StudySessionDao
import com.example.studyplanner.data.Subject
import com.example.studyplanner.data.SubjectDao
import com.example.studyplanner.data.Task
import com.example.studyplanner.data.TaskDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var subjectDao: SubjectDao
    private lateinit var taskDao: TaskDao
    private lateinit var sessionDao: StudySessionDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        db = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java
        ).build()

        subjectDao = db.subjectDao()
        taskDao = db.taskDao()
        sessionDao = db.studySessionDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun subjectCrud() = runBlocking {
        val id = subjectDao.insert(
            Subject(name = "Mobile Computing")
        ).toInt()

        assertEquals(
            "Mobile Computing",
            subjectDao.getById(id)?.name
        )

        subjectDao.update(
            Subject(id = id, name = "Mobile")
        )

        assertEquals("Mobile", subjectDao.getById(id)?.name)

        assertEquals(1, subjectDao.getAll().first().size)

        subjectDao.delete(
            Subject(id = id, name = "Mobile")
        )

        assertNull(subjectDao.getById(id))
    }

    @Test
    fun taskCrud() = runBlocking {
        val subjectId = subjectDao.insert(
            Subject(name = "Math")
        ).toInt()

        val taskId = taskDao.insert(
            Task(
                subjectId = subjectId,
                title = "Sheet 1",
                type = "Assignment",
                deadline = 1000L
            )
        ).toInt()

        val task = taskDao.getById(taskId)!!

        assertEquals("Sheet 1", task.title)

        taskDao.update(task.copy(isDone = true))

        assertTrue(taskDao.getById(taskId)!!.isDone)

        assertEquals(
            1,
            taskDao.getBySubject(subjectId).first().size
        )

        taskDao.delete(task)

        assertNull(taskDao.getById(taskId))
    }

    @Test
    fun deletingSubjectDeletesItsTasks() = runBlocking {
        val subjectId = subjectDao.insert(
            Subject(name = "Physics")
        ).toInt()

        taskDao.insert(
            Task(
                subjectId = subjectId,
                title = "Quiz 1",
                type = "Quiz",
                deadline = 1000L
            )
        )

        taskDao.insert(
            Task(
                subjectId = subjectId,
                title = "Lab 2",
                type = "Assignment",
                deadline = 2000L
            )
        )

        subjectDao.delete(
            Subject(id = subjectId, name = "Physics")
        )

        assertTrue(
            taskDao.getBySubject(subjectId).first().isEmpty()
        )
    }

    @Test
    fun tasksBetweenDates() = runBlocking {
        val subjectId = subjectDao.insert(
            Subject(name = "Networks")
        ).toInt()

        taskDao.insert(
            Task(subjectId = subjectId, title = "Early", type = "Quiz", deadline = 100L)
        )

        taskDao.insert(
            Task(subjectId = subjectId, title = "Inside", type = "Exam", deadline = 500L)
        )

        taskDao.insert(
            Task(subjectId = subjectId, title = "Late", type = "Project", deadline = 900L)
        )

        val result = taskDao.getBetween(400L, 600L).first()

        assertEquals(1, result.size)
        assertEquals("Inside", result[0].title)
    }

    // Phase 2: Study Sessions

    @Test
    fun upcomingSessionsJoinTaskAndSubject() = runBlocking {
        val subjectId = subjectDao.insert(
            Subject(name = "Mobile Computing")
        ).toInt()

        val taskId = taskDao.insert(
            Task(
                subjectId = subjectId,
                title = "Quiz 2",
                type = "Quiz",
                deadline = 5000L
            )
        ).toInt()

        sessionDao.insertAll(
            listOf(
                StudySession(
                    taskId = taskId,
                    startTime = 300L,
                    endTime = 400L,
                    note = "Second"
                ),
                StudySession(
                    taskId = taskId,
                    startTime = 100L,
                    endTime = 200L,
                    note = "First"
                ),
                StudySession(
                    taskId = taskId,
                    startTime = 10L,
                    endTime = 20L,
                    note = "Already over"
                )
            )
        )

        val plan = sessionDao.getUpcoming(50L).first()

        assertEquals(2, plan.size)
        assertEquals("First", plan[0].note)
        assertEquals("Quiz 2", plan[0].taskTitle)
        assertEquals("Mobile Computing", plan[0].subjectName)
    }

    @Test
    fun deletingTaskDeletesItsSessions() = runBlocking {
        val subjectId = subjectDao.insert(
            Subject(name = "Databases")
        ).toInt()

        val taskId = taskDao.insert(
            Task(
                subjectId = subjectId,
                title = "Project",
                type = "Project",
                deadline = 5000L
            )
        ).toInt()

        sessionDao.insertAll(
            listOf(
                StudySession(
                    taskId = taskId,
                    startTime = 100L,
                    endTime = 200L
                )
            )
        )

        taskDao.delete(taskDao.getById(taskId)!!)

        assertTrue(
            sessionDao.getUpcoming(0L).first().isEmpty()
        )
    }

    // Bonus: Transaction rollback test

    @Test
    fun replaceFrom_whenInsertFails_rollsBackDeletion() = runBlocking {

        // Create valid subject and task
        val subjectId = subjectDao.insert(
            Subject(name = "Math")
        ).toInt()

        val taskId = taskDao.insert(
            Task(
                subjectId = subjectId,
                title = "Assignment",
                type = "Assignment",
                deadline = 5000L
            )
        ).toInt()

        val now = System.currentTimeMillis()

        // Insert an existing session
        val oldSession = StudySession(
            taskId = taskId,
            startTime = now + 60000L,
            endTime = now + 120000L,
            note = "Old session"
        )

        sessionDao.insertAll(listOf(oldSession))

        // This session has an invalid task ID
        val invalidSession = StudySession(
            taskId = 999999,
            startTime = now + 180000L,
            endTime = now + 240000L,
            note = "Invalid session"
        )

        // Attempt replacement; insertion should fail
        try {
            sessionDao.replaceFrom(
                from = now,
                sessions = listOf(invalidSession)
            )

            fail("Expected foreign key constraint exception")

        } catch (expected: SQLiteConstraintException) {
            // Expected exception
        }

        // Old session must remain after transaction rollback
        val remainingSessions = sessionDao
            .getUpcoming(now)
            .first()

        assertEquals(1, remainingSessions.size)
        assertEquals("Old session", remainingSessions[0].note)
        assertEquals("Assignment", remainingSessions[0].taskTitle)
    }
}
