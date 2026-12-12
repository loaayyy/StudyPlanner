
package com.example.studyplanner.ai

import com.example.studyplanner.data.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.mockito.kotlin.*

class ActionExecutorTest {

    private val subjectDao: SubjectDao = mock()
    private val taskDao: TaskDao = mock()
    private val sessionDao: StudySessionDao = mock()

    private val executor = ActionExecutor(
        subjectDao,
        taskDao,
        sessionDao
    )

    // 1. Add Subject
    @Test
    fun addSubject_insertsNewSubject() = runTest {
        whenever(subjectDao.getByName("Physics"))
            .thenReturn(null)

        val result = executor.execute(
            listOf(AgentAction.AddSubject("Physics"))
        )

        verify(subjectDao).insert(Subject(name = "Physics"))
        assertTrue(result[0].startsWith("✓"))
    }

    // 2. Add Task
    @Test
    fun addTask_insertsTaskWithCorrectSubjectId() = runTest {
        val subject = Subject(id = 7, name = "Math")

        whenever(subjectDao.getByName("Math"))
            .thenReturn(subject)

        val action = AgentAction.AddTask(
            subjectName = "Math",
            title = "Assignment 1",
            type = "Assignment",
            deadline = 1797000000000L,
            notes = "Chapter 1"
        )

        val result = executor.execute(listOf(action))

        verify(taskDao).insert(
            Task(
                subjectId = 7,
                title = "Assignment 1",
                type = "Assignment",
                deadline = 1797000000000L,
                notes = "Chapter 1"
            )
        )

        assertTrue(result[0].startsWith("✓"))
    }

    // 3. Update Task
    @Test
    fun updateTask_updatesExistingTask() = runTest {
        val task = Task(
            id = 5,
            subjectId = 2,
            title = "Old title",
            type = "Assignment",
            deadline = 1000L,
            notes = "Old notes"
        )

        whenever(taskDao.getById(5))
            .thenReturn(task)

        val result = executor.execute(
            listOf(
                AgentAction.UpdateTask(
                    taskId = 5,
                    title = "New title",
                    type = null,
                    deadline = null,
                    notes = null
                )
            )
        )

        verify(taskDao).update(
            task.copy(title = "New title")
        )

        assertTrue(result[0].startsWith("✓"))
    }

    // 4. Delete Task
    @Test
    fun deleteTask_removesExistingTask() = runTest {
        val task = Task(
            id = 3,
            subjectId = 1,
            title = "Quiz",
            type = "Quiz",
            deadline = 2000L
        )

        whenever(taskDao.getById(3))
            .thenReturn(task)

        val result = executor.execute(
            listOf(AgentAction.DeleteTask(3))
        )

        verify(taskDao).delete(task)
        assertTrue(result[0].startsWith("✓"))
    }

    // 5. Set Done
    @Test
    fun setDone_updatesTaskStatus() = runTest {
        val task = Task(
            id = 4,
            subjectId = 1,
            title = "Project",
            type = "Project",
            deadline = 3000L,
            isDone = false
        )

        whenever(taskDao.getById(4))
            .thenReturn(task)

        val result = executor.execute(
            listOf(AgentAction.SetDone(4, true))
        )

        verify(taskDao).update(
            task.copy(isDone = true)
        )

        assertTrue(result[0].startsWith("✓"))
    }

    // 6. Save Study Plan
    @Test
    fun savePlan_deletesOldSessionsAndInsertsNewOnes() = runTest {
        whenever(taskDao.getById(2))
            .thenReturn(
                Task(
                    id = 2,
                    subjectId = 1,
                    title = "Assignment",
                    type = "Assignment",
                    deadline = 5000L
                )
            )

        val action = AgentAction.SavePlan(
            sessions = listOf(
                PlannedSession(
                    taskId = 2,
                    startTime = 1797000000000L,
                    endTime = 1797003600000L,
                    note = "Study chapter 1"
                )
            )
        )

        val result = executor.execute(listOf(action))

        verify(sessionDao).replaceFrom(
            any(),
            eq(
                listOf(
                    StudySession(
                        taskId = 2,
                        startTime = 1797000000000L,
                        endTime = 1797003600000L,
                        note = "Study chapter 1"
                    )
                )
            )
        )

        assertTrue(result[0].startsWith("✓"))
    }

    // 7. Error handling
    @Test
    fun addTask_whenSubjectDoesNotExist_returnsFailure() = runTest {
        whenever(subjectDao.getByName("Unknown"))
            .thenReturn(null)

        val action = AgentAction.AddTask(
            subjectName = "Unknown",
            title = "Task",
            type = "Assignment",
            deadline = 1797000000000L,
            notes = ""
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(taskDao, never()).insert(any())
    }

    @Test
    fun addTask_withEmptyTitle_returnsFailure() = runTest {
        val subject = Subject(id = 7, name = "Math")

        whenever(subjectDao.getByName("Math"))
            .thenReturn(subject)

        val action = AgentAction.AddTask(
            subjectName = "Math",
            title = "   ",
            type = "Assignment",
            deadline = 1797000000000L,
            notes = ""
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(taskDao, never()).insert(any())
    }

    @Test
    fun addTask_withInvalidDeadline_returnsFailure() = runTest {
        val subject = Subject(id = 7, name = "Math")
        whenever(subjectDao.getByName("Math")).thenReturn(subject)

        val action = AgentAction.AddTask(
            subjectName = "Math",
            title = "Assignment",
            type = "Assignment",
            deadline = 0L,
            notes = ""
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(taskDao, never()).insert(any())
    }

    @Test
    fun addTask_withEmptyType_returnsFailure() = runTest {
        val subject = Subject(id = 7, name = "Math")
        whenever(subjectDao.getByName("Math")).thenReturn(subject)

        val action = AgentAction.AddTask(
            subjectName = "Math",
            title = "Assignment",
            type = "   ",
            deadline = 1797000000000L,
            notes = ""
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(taskDao, never()).insert(any())
    }

    @Test
    fun addSubject_whenSubjectAlreadyExists_returnsFailure() = runTest {
        val existingSubject = Subject(id = 7, name = "Math")
        whenever(subjectDao.getByName("Math"))
            .thenReturn(existingSubject)

        val action = AgentAction.AddSubject("Math")

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(subjectDao, never()).insert(any())
    }

    @Test
    fun savePlan_withOverlappingSessions_returnsFailure() = runTest {
        val sessions = listOf(
            PlannedSession(
                taskId = 1,
                startTime = 1000L,
                endTime = 3000L,
                note = "First session"
            ),
            PlannedSession(
                taskId = 2,
                startTime = 2000L,
                endTime = 4000L,
                note = "Second session"
            )
        )

        val action = AgentAction.SavePlan(sessions)

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(sessionDao, never()).replaceFrom(any(), any())
    }

    @Test
    fun savePlan_withInvalidTimeRange_returnsFailure() = runTest {
        val action = AgentAction.SavePlan(
            listOf(
                PlannedSession(
                    taskId = 1,
                    startTime = 3000L,
                    endTime = 2000L,
                    note = "Invalid session"
                )
            )
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(sessionDao, never()).replaceFrom(any(), any())
    }

    @Test
    fun savePlan_withEmptySessions_returnsFailure() = runTest {
        val result = executor.execute(
            listOf(AgentAction.SavePlan(emptyList()))
        )

        assertTrue(result[0].startsWith("✗"))
        verify(sessionDao, never()).replaceFrom(any(), any())
    }

    @Test
    fun savePlan_withMissingTask_returnsFailure() = runTest {
        whenever(taskDao.getById(999)).thenReturn(null)

        val action = AgentAction.SavePlan(
            listOf(
                PlannedSession(
                    taskId = 999,
                    startTime = 1000L,
                    endTime = 2000L,
                    note = "Study session"
                )
            )
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(sessionDao, never()).replaceFrom(any(), any())
    }

    @Test
    fun updateTask_withInvalidId_returnsFailure() = runTest {
        val action = AgentAction.UpdateTask(
            taskId = 0,
            title = "Updated title",
            type = null,
            deadline = null,
            notes = null
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(taskDao, never()).update(any())
    }

    @Test
    fun addSubject_withEmptyName_returnsFailure() = runTest {
        val result = executor.execute(
            listOf(AgentAction.AddSubject("   "))
        )

        assertTrue(result[0].startsWith("✗"))
        verify(subjectDao, never()).insert(any())
    }
}
