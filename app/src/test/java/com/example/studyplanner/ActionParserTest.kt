
package com.example.studyplanner

import com.example.studyplanner.ai.ActionParser
import com.example.studyplanner.ai.AgentAction
import org.junit.Assert.*
import org.junit.Test

class ActionParserTest {

    @Test
    fun parseAddSubject_returnsCorrectAction() {
        val json = """
            {
                "message": "Subject added",
                "actions": [
                    {
                        "type": "ADD_SUBJECT",
                        "name": "Math"
                    }
                ]
            }
        """.trimIndent()

        val result = ActionParser.parse(json)

        assertEquals("Subject added", result.message)
        assertEquals(1, result.actions.size)
        assertEquals(
            AgentAction.AddSubject("Math"),
            result.actions[0]
        )
    }

    @Test
    fun parseAddTask_returnsCorrectAction() {
        val json = """
            {
                "message": "Task added",
                "actions": [
                    {
                        "type": "ADD_TASK",
                        "subjectName": "Math",
                        "title": "Assignment 1",
                        "taskType": "Assignment",
                        "deadline": 1797000000000,
                        "notes": "Chapter 1"
                    }
                ]
            }
        """.trimIndent()

        val result = ActionParser.parse(json)

        assertEquals(1, result.actions.size)

        val action = result.actions[0] as AgentAction.AddTask
        assertEquals("Math", action.subjectName)
        assertEquals("Assignment 1", action.title)
        assertEquals("Assignment", action.type)
        assertEquals(1797000000000L, action.deadline)
        assertEquals("Chapter 1", action.notes)
    }

    @Test
    fun parseUpdateTask_returnsCorrectAction() {
        val json = """
            {
                "message": "Task updated",
                "actions": [
                    {
                        "type": "UPDATE_TASK",
                        "taskId": 5,
                        "title": "New title",
                        "taskType": "Project",
                        "deadline": 1797000000000,
                        "notes": "Updated notes"
                    }
                ]
            }
        """.trimIndent()

        val result = ActionParser.parse(json)

        val action = result.actions[0] as AgentAction.UpdateTask

        assertEquals(5, action.taskId)
        assertEquals("New title", action.title)
        assertEquals("Project", action.type)
        assertEquals(1797000000000L, action.deadline)
        assertEquals("Updated notes", action.notes)
    }

    @Test
    fun parseDeleteTaskAndSetDone_returnsBothActions() {
        val json = """
            {
                "message": "Tasks updated",
                "actions": [
                    {
                        "type": "DELETE_TASK",
                        "taskId": 3
                    },
                    {
                        "type": "SET_DONE",
                        "taskId": 4,
                        "done": true
                    }
                ]
            }
        """.trimIndent()

        val result = ActionParser.parse(json)

        assertEquals(2, result.actions.size)
        assertEquals(AgentAction.DeleteTask(3), result.actions[0])
        assertEquals(AgentAction.SetDone(4, true), result.actions[1])
    }

    @Test
    fun parseSavePlan_returnsCorrectSessions() {
        val json = """
            {
                "message": "Plan saved",
                "actions": [
                    {
                        "type": "SAVE_PLAN",
                        "sessions": [
                            {
                                "taskId": 2,
                                "startTime": 1797000000000,
                                "endTime": 1797003600000,
                                "note": "Study chapter 1"
                            }
                        ]
                    }
                ]
            }
        """.trimIndent()

        val result = ActionParser.parse(json)

        val action = result.actions[0] as AgentAction.SavePlan

        assertEquals(1, action.sessions.size)
        assertEquals(2, action.sessions[0].taskId)
        assertEquals(1797000000000L, action.sessions[0].startTime)
        assertEquals(1797003600000L, action.sessions[0].endTime)
        assertEquals("Study chapter 1", action.sessions[0].note)
    }

    @Test
    fun parseInvalidJson_returnsRawMessageAndNoActions() {
        val raw = "This is not valid JSON"

        val result = ActionParser.parse(raw)

        assertEquals(raw, result.message)
        assertTrue(result.actions.isEmpty())
    }

    @Test
    fun parseInvalidAction_skipsItAndKeepsValidActions() {
        val json = """
            {
                "message": "Done",
                "actions": [
                    {
                        "type": "UNKNOWN_ACTION"
                    },
                    {
                        "type": "ADD_SUBJECT",
                        "name": "Physics"
                    }
                ]
            }
        """.trimIndent()

        val result = ActionParser.parse(json)

        assertEquals(1, result.actions.size)
        assertEquals(
            AgentAction.AddSubject("Physics"),
            result.actions[0]
        )
    }
}
