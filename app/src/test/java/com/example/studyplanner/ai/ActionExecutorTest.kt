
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

        verify(sessionDao).deleteFrom(any())
        verify(sessionDao).insertAll(
            listOf(
                StudySession(
                    taskId = 2,
                    startTime = 1797000000000L,
                    endTime = 1797003600000L,
                    note = "Study chapter 1"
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
}
