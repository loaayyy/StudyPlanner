package com.example.studyplanner.ai

import com.example.studyplanner.data.StudySessionDao
import com.example.studyplanner.data.Subject
import com.example.studyplanner.data.SubjectDao
import com.example.studyplanner.data.Task
import com.example.studyplanner.data.TaskDao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

/**
 * Sayed (M5): Mockito tests for ActionExecutor.
 * The DAOs are mocks (fake objects), so no database or emulator is needed.
 * These cover the failure paths and the "one action does not stop the others" rule.
 */
class ActionExecutorMockitoTest {

    private val subjectDao: SubjectDao = mock()
    private val taskDao: TaskDao = mock()
    private val sessionDao: StudySessionDao = mock()

    private val executor = ActionExecutor(subjectDao, taskDao, sessionDao)

    private val quiz = Task(
        id = 7,
        subjectId = 1,
        title = "Quiz 2",
        type = "Quiz",
        deadline = 5000L,
        isDone = true
    )

    // 1. Deleting a task that does not exist: error, and nothing is deleted
    @Test
    fun deleteTask_whenTaskNotFound_returnsFailureAndNeverDeletes() = runTest {
        whenever(taskDao.getById(99)).thenReturn(null)

        val result = executor.execute(listOf(AgentAction.DeleteTask(99)))

        assertEquals("✗ Task not found: 99", result[0])
        verify(taskDao, never()).delete(any())
    }

    // 2. Marking a task as NOT done
    @Test
    fun setDone_false_marksTaskAsNotDone() = runTest {
        whenever(taskDao.getById(7)).thenReturn(quiz)

        val result = executor.execute(listOf(AgentAction.SetDone(7, false)))

        verify(taskDao).update(quiz.copy(isDone = false))
        assertTrue(result[0].startsWith("✓"))
    }

    // 3. Update with no fields: error, and the database is never touched
    @Test
    fun updateTask_withNoFields_returnsFailureAndNeverTouchesDatabase() = runTest {
        val action = AgentAction.UpdateTask(
            taskId = 7,
            title = null,
            type = null,
            deadline = null,
            notes = null
        )

        val result = executor.execute(listOf(action))

        assertTrue(result[0].startsWith("✗"))
        verify(taskDao, never()).getById(any())
        verify(taskDao, never()).update(any())
    }

    // 4. A plan with a session for a missing task: error, and nothing is saved
    @Test
    fun savePlan_whenTaskMissing_returnsFailureAndNeverSaves() = runTest {
        whenever(taskDao.getById(5)).thenReturn(null)

        val plan = AgentAction.SavePlan(
            listOf(
                PlannedSession(
                    taskId = 5,
                    startTime = 1797000000000L,
                    endTime = 1797003600000L,
                    note = "Revise"
                )
            )
        )

        val result = executor.execute(listOf(plan))

        assertEquals("✗ Task not found: 5", result[0])
        verify(sessionDao, never()).replaceFrom(any(), any())
    }

    // 5. One failed action does not stop the next one
    @Test
    fun execute_failedActionDoesNotStopTheNextOne() = runTest {
        whenever(taskDao.getById(99)).thenReturn(null)
        whenever(subjectDao.getByName("Physics")).thenReturn(null)

        val results = executor.execute(
            listOf(
                AgentAction.DeleteTask(99),          // fails
                AgentAction.AddSubject("Physics")    // still runs
            )
        )

        assertEquals(2, results.size)
        assertTrue(results[0].startsWith("✗"))
        assertTrue(results[1].startsWith("✓"))
        verify(subjectDao).insert(Subject(name = "Physics"))
    }
}