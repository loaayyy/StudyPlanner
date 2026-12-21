package com.example.studyplanner.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Sends the conversation to Gemini with OkHttp.
 * Each item of `messages` is {"role": "system" | "user" | "model", "text": "..."}.
 */
class GeminiClient(private val apiKey: String) {

    private val http = OkHttpClient.Builder()
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    /** Throws IOException on network or API errors. */
    suspend fun complete(messages: JSONArray): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw IOException("Missing Gemini API key. Add GEMINI_API_KEY to local.properties.")
        }

        val request = Request.Builder()
            .url("$BASE_URL/$MODEL:generateContent")
            .header("x-goog-api-key", apiKey)
            .post(buildBody(messages).toString().toRequestBody(JSON_TYPE))
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Gemini error ${response.code}: ${errorMessage(body)}")
            }
            extractReply(body)
        }
    }

    private fun buildBody(messages: JSONArray): JSONObject {
        val contents = JSONArray()
        var systemText = ""

        for (i in 0 until messages.length()) {
            val message = messages.getJSONObject(i)
            val role = message.getString("role")
            val text = message.getString("text")

            if (role == "system") {
                systemText = text
            } else {
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
            }
        }

        return JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText)))
            )
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.2)
                    .put("responseMimeType", "application/json")
            )
    }

    private fun extractReply(body: String): String {
        try {
            return JSONObject(body)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        } catch (e: JSONException) {
            throw IOException("Gemini sent an empty or unexpected reply")
        }
    }

    private fun errorMessage(body: String): String =
        try {
            JSONObject(body).getJSONObject("error").getString("message")
        } catch (e: JSONException) {
            "unknown error"
        }

    private companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        const val MODEL = "gemini-3.5-flash-lite"   // flash is often overloaded (503), lite is fast    const val MODEL = "gemini-3.5-flash"   // change it if your key uses another model
        val JSON_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}