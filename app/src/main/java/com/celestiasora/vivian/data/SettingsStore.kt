package com.celestiasora.vivian.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Small, synchronous preferences store. Chat history is cached here so the
 * app opens instantly and keeps unsent/unsynced turns during an outage.
 */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("vivian_settings", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        set(value) = prefs.edit().putString(KEY_BASE_URL, normalizeBaseUrl(value)).apply()

    var authUrl: String
        get() = prefs.getString(KEY_AUTH_URL, DEFAULT_AUTH_URL) ?: DEFAULT_AUTH_URL
        set(value) = prefs.edit().putString(KEY_AUTH_URL, normalizeBaseUrl(value)).apply()

    var email: String
        get() = prefs.getString(KEY_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_EMAIL, value).apply()

    var language: String
        get() = prefs.getString(KEY_LANGUAGE, "th") ?: "th"
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    var muted: Boolean
        get() = prefs.getBoolean(KEY_MUTED, false)
        set(value) = prefs.edit().putBoolean(KEY_MUTED, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var activeSceneId: String?
        get() = prefs.getString(KEY_ACTIVE_SCENE, null)
        set(value) = prefs.edit().putString(KEY_ACTIVE_SCENE, value).apply()

    var cachedInstructions: String
        get() = prefs.getString(KEY_INSTRUCTIONS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_INSTRUCTIONS, value).apply()

    var voiceId: String
        get() = prefs.getString(KEY_VOICE_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_VOICE_ID, value).apply()

    fun loadChat(): ChatCache? {
        val raw = prefs.getString(KEY_CHAT, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val id = root.optString("id")
            if (id.isBlank()) return null
            val title = root.optString("title")
            val array = root.optJSONArray("messages") ?: JSONArray()
            val messages = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val text = item.optString("text")
                    if (text.isBlank()) continue
                    add(
                        ChatMessage(
                            id = item.optString("id"),
                            role = item.optString("role", "user"),
                            text = text,
                            timestamp = item.optString("timestamp"),
                            hasImage = item.optBoolean("hasImage", false),
                        )
                    )
                }
            }
            ChatCache(id, title, messages)
        } catch (_: Exception) {
            null
        }
    }

    fun saveChat(conversationId: String, title: String, messages: List<ChatMessage>) {
        if (conversationId.isBlank()) return
        try {
            val array = JSONArray()
            messages.asSequence()
                .filter { !it.pending && !it.failed && it.text.isNotBlank() }
                .toList()
                .takeLast(MAX_CACHED_MESSAGES)
                .forEach { message ->
                    array.put(
                        JSONObject()
                            .put("id", message.id)
                            .put("role", message.role)
                            .put("text", message.text.take(MAX_CACHED_TEXT))
                            .put("timestamp", message.timestamp)
                            .put("hasImage", message.hasImage)
                    )
                }
            val root = JSONObject()
                .put("id", conversationId)
                .put("title", title)
                .put("messages", array)
            prefs.edit().putString(KEY_CHAT, root.toString()).apply()
        } catch (_: Exception) {
            // A cache write must never break the live conversation.
        }
    }

    fun clearChat() {
        prefs.edit().remove(KEY_CHAT).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://vivianlabs.vercel.app"
        const val DEFAULT_AUTH_URL = "https://vivianauth.celestiasora.workers.dev"

        private const val KEY_BASE_URL = "base_url"
        private const val KEY_AUTH_URL = "auth_url"
        private const val KEY_EMAIL = "email"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_MUTED = "muted"
        private const val KEY_THEME = "theme"
        private const val KEY_ACTIVE_SCENE = "active_scene"
        private const val KEY_INSTRUCTIONS = "instructions"
        private const val KEY_VOICE_ID = "voice_id"
        private const val KEY_CHAT = "chat_cache"
        private const val MAX_CACHED_MESSAGES = 160
        private const val MAX_CACHED_TEXT = 16_000

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return DEFAULT_BASE_URL
            val parsed = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return DEFAULT_BASE_URL
            val scheme = parsed.scheme?.lowercase()
            val host = parsed.host ?: return DEFAULT_BASE_URL
            val local = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2"
            if (scheme != "https" && !(scheme == "http" && local)) return DEFAULT_BASE_URL
            val port = if (parsed.port > 0) ":${parsed.port}" else ""
            val path = parsed.path?.takeIf { it.isNotBlank() && it != "/" }?.trimEnd('/') ?: ""
            return "$scheme://$host$port$path"
        }
    }
}
