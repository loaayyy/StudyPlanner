package com.example.studyplanner.ai

import android.content.Context

// Starter (Loay): signatures only. Salma writes the bodies.

data class AgentResult(val reply: String, val results: List<String>)

data class ChatLine(val fromUser: Boolean, val text: String)

/** The only class the screens call. */
class AgentSession(context: Context) {
    suspend fun send(userText: String): AgentResult = TODO("Salma")
    fun clear(): Unit = TODO("Salma")              // forget this session's history
    fun history(): List<ChatLine> = TODO("Salma")  // saved conversation, for the screens to show
}