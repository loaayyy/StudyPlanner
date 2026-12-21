package com.example.studyplanner.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

/**
 * Sends the conversation to Gemini with OkHttp.
 * Each item of `messages` is {"role": "system" | "user" | "model", "text": "..."}.
 *
 * Free Gemini models are sometimes busy (503 "high demand", 429, timeout).
 * When that happens we wait a moment and try the next model in [MODELS],
 * so the student only sees an error if every model is busy.
 */
class GeminiClient(private val apiKey: String) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    /** Throws IOException on network or API errors. */
    suspend fun complete(messages: JSONArray): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw IOException("Missing Gemini API key. Add GEMINI_API_KEY to local.properties.")
        }

        val body = buildBody(messages).toString()
        var lastError = "unknown error"

        // Try each model in order; move to the next one only when a model is busy
        for ((index, model) in MODELS.withIndex()) {
            if (index > 0) delay(RETRY_DELAY_MS)
            try {
                return@withContext send(model, body)
            } catch (e: BusyException) {
                lastError = e.message ?: lastError
            }
        }

        throw IOException("All Gemini models are busy right now. Please try again in a minute. ($lastError)")
    }

    /** One request to one model. Throws BusyException when another model should be tried. */
    private fun send(model: String, body: String): String {
        val request = Request.Builder()
            .url("$BASE_URL/$model:generateContent")
            .header("x-goog-api-key", apiKey)
            .post(body.toRequestBody(JSON_TYPE))
            .build()

        try {
            return http.newCall(request).execute().use {
                val text = it.body?.string().orEmpty()
                if (it.isSuccessful) {
                    extractReply(text)
                } else {
                    val code = it.code
                    val message = "Gemini error $code: ${errorMessage(text)}"

                    // 404 = model not available, 429 = limit reached, 5xx = busy -> try the next model.
                    // Other errors (400 bad request, 401/403 wrong key) are the same for every model -> stop.
                    if (code == 404 || code == 429 || code >= 500) {
                        throw BusyException("$model: $message")
                    }
                    throw IOException(message)
                }
            }
        } catch (e: InterruptedIOException) {
            // The model took longer than callTimeout -> try the next model
            throw BusyException("$model: timeout")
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

    /** The model was busy or not available: try the next one. */
    private class BusyException(message: String) : IOException(message)

    private companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

        /** Tried in this order. The first is the fastest; the others are backups. */
        val MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-flash-lite-latest",
            "gemini-3.1-flash-lite",
            "gemini-3-flash-preview"   // slower, last backup
        )

        const val RETRY_DELAY_MS = 1000L
        val JSON_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}