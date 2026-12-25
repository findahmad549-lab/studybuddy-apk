package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.model.ChatMessage
import com.example.model.FormulaSubject
import com.example.model.StudyChatSession
import com.example.model.StudyFormula
import com.example.model.StudyTopic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val CHAT_PREFS_NAME = "study_hub_chats_prefs"
private const val KEY_CHAT_SESSIONS = "studyChatSessionsJson"
private const val KEY_ACTIVE_CHAT_ID = "studyActiveChatId"
private const val KEY_CUSTOM_FORMULAS = "studyCustomFormulasJson"

class StudyChatRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(CHAT_PREFS_NAME, Context.MODE_PRIVATE)
    private val chatImagesDir: File by lazy {
        File(context.filesDir, "chat_images").apply {
            if (!exists()) mkdirs()
        }
    }

    fun loadSessions(): Pair<List<StudyChatSession>, String> {
        val raw = runCatching { prefs.getString(KEY_CHAT_SESSIONS, null) }.getOrNull()
        val parsed = if (!raw.isNullOrBlank()) {
            runCatching { parseSessions(JSONArray(raw)) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val sessions = if (parsed.isEmpty()) {
            listOf(createEmptySession())
        } else {
            parsed.distinctBy { it.id }.sortedByDescending { it.updatedAt }
        }

        val savedActiveId = runCatching { prefs.getString(KEY_ACTIVE_CHAT_ID, null) }.getOrNull()
        val activeId = if (savedActiveId != null && sessions.any { it.id == savedActiveId }) {
            savedActiveId
        } else {
            sessions.first().id
        }
        return sessions to activeId
    }

    fun saveSessions(sessions: List<StudyChatSession>, activeChatId: String) {
        val arr = JSONArray()
        sessions.forEach { session ->
            val msgArr = JSONArray()
            session.messages
                .filter { !it.isStreaming }
                .forEach { msg ->
                    msgArr.put(
                        JSONObject().apply {
                            put("id", msg.id)
                            put("isUser", msg.isUser)
                            put("text", msg.text)
                            if (msg.topicLabel != null) put("topicLabel", msg.topicLabel)
                            if (msg.imagePath != null) put("imagePath", msg.imagePath)
                            put("isImageGeneration", msg.isImageGeneration)
                            put("isError", msg.isError)
                        }
                    )
                }
            arr.put(
                JSONObject().apply {
                    put("id", session.id)
                    put("title", session.title)
                    if (session.topic != null) put("topic", session.topic.name)
                    put("updatedAt", session.updatedAt)
                    put("messages", msgArr)
                }
            )
        }
        prefs.edit()
            .putString(KEY_CHAT_SESSIONS, arr.toString())
            .putString(KEY_ACTIVE_CHAT_ID, activeChatId)
            .apply()
    }

    fun createEmptySession(topic: StudyTopic? = null): StudyChatSession {
        return StudyChatSession(
            id = UUID.randomUUID().toString(),
            title = topic?.let { "${it.label} Study" } ?: "New Study Chat",
            topic = topic,
            messages = emptyList(),
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun saveGeneratedChatImage(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val file = File(chatImagesDir, "ai_${UUID.randomUUID()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        file.absolutePath
    }

    fun loadCustomFormulas(): List<StudyFormula> {
        val raw = runCatching { prefs.getString(KEY_CUSTOM_FORMULAS, null) }.getOrNull()
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val subjectName = obj.optString("subject", FormulaSubject.MATH.name)
                    val subject = FormulaSubject.entries.firstOrNull { it.name == subjectName }
                        ?: FormulaSubject.MATH
                    add(
                        StudyFormula(
                            id = obj.getString("id"),
                            subject = subject,
                            chapter = obj.optString("chapter", "AI Formula"),
                            title = obj.getString("title"),
                            expression = obj.getString("expression"),
                            notes = obj.optString("notes", ""),
                            isCustomSaved = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomFormulas(formulas: List<StudyFormula>) {
        val arr = JSONArray()
        formulas.forEach { formula ->
            arr.put(
                JSONObject().apply {
                    put("id", formula.id)
                    put("subject", formula.subject.name)
                    put("chapter", formula.chapter)
                    put("title", formula.title)
                    put("expression", formula.expression)
                    put("notes", formula.notes)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_FORMULAS, arr.toString()).apply()
    }

    private fun parseSessions(arr: JSONArray): List<StudyChatSession> {
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val topicName = obj.optString("topic", "")
                val topic = StudyTopic.entries.firstOrNull { it.name == topicName }
                val msgArr = obj.optJSONArray("messages") ?: JSONArray()
                val messages = buildList {
                    for (j in 0 until msgArr.length()) {
                        val m = msgArr.getJSONObject(j)
                        val imagePath = m.optString("imagePath", "").ifBlank { null }
                        add(
                            ChatMessage(
                                id = m.getString("id"),
                                isUser = m.getBoolean("isUser"),
                                text = m.optString("text", ""),
                                topicLabel = m.optString("topicLabel", "").ifBlank { null },
                                imagePath = if (imagePath != null && File(imagePath).exists()) imagePath else null,
                                isImageGeneration = m.optBoolean("isImageGeneration", false),
                                isStreaming = false,
                                isError = m.optBoolean("isError", false)
                            )
                        )
                    }
                }
                add(
                    StudyChatSession(
                        id = obj.getString("id"),
                        title = obj.optString("title", "Study Chat"),
                        topic = topic,
                        messages = messages,
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }
}
