package com.example.studyplanner.ai

import org.json.JSONArray

// Starter (Loay): signature only. Salma writes the body.
class GeminiClient(private val apiKey: String) {
    /** Throws IOException on network or API errors. */
    suspend fun complete(messages: JSONArray): String = TODO("Salma")
}