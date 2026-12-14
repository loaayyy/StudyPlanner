package com.example.studyplanner.ai

import android.content.Context
import com.example.studyplanner.BuildConfig
import com.example.studyplanner.data.AppDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

data class AgentResult(val reply: String, val results: List<String>)

data class ChatLine(val fromUser: Boolean, val text: String)

/** The only class the screens call. */
class AgentSession(context: Context) {

    private val database = AppDatabase.getInstance(context)
    private val gemini = GeminiClient(BuildConfig.GEMINI_API_KEY)
    private val executor = ActionExecutor(
        database.subjectDao(),
        database.taskDao(),
        database.studySessionDao()
    )
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lines = loadHistory().toMutableList()

    suspend fun send(userText: String): AgentResult {
        val subjects = database.subjectDao().getAllOnce()
        val tasks = database.taskDao().getAllOnce()

        val messages = JSONArray()
            .put(message("system", PromptBuilder.build(subjects, tasks)))
        lines.takeLast(MAX_HISTORY_LINES).forEach {
            messages.put(message(if (it.fromUser) "user" else "model", it.text))
        }
        messages.put(message("user", userText))

        val raw = try {
            gemini.complete(messages)
        } catch (e: IOException) {
            return AgentResult("Couldn't reach Gemini. ${e.message}", emptyList())
        }

        val reply = ActionParser.parse(raw)
        val results = executor.execute(reply.actions)

        lines.add(ChatLine(fromUser = true, text = userText))
        lines.add(ChatLine(fromUser = false, text = reply.message))
        saveHistory()

        return AgentResult(reply.message, results)
    }

    /** Forgets this session's history. */
    fun clear() {
        lines.clear()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    /** Saved conversation, for the screens to show. */
    fun history(): List<ChatLine> = lines.toList()

    private fun message(role: String, text: String): JSONObject =
        JSONObject().put("role", role).put("text", text)

    private fun saveHistory() {
        val array = JSONArray()
        lines.forEach {
            array.put(JSONObject().put("fromUser", it.fromUser).put("text", it.text))
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    private fun loadHistory(): List<ChatLine> {
        val saved = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(saved)
            (0 until array.length()).map {
                val item = array.getJSONObject(it)
                ChatLine(item.getBoolean("fromUser"), item.getString("text"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFS_NAME = "agent_session"
        const val KEY_HISTORY = "history"
        const val MAX_HISTORY_LINES = 20
    }
}