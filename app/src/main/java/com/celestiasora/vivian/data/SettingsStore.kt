package com.celestiasora.vivian.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SettingsStore(context: Context) : UpdateMetadataStore {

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

    var activeModelId: String?
        get() = prefs.getString(KEY_ACTIVE_MODEL, null)
        set(value) = prefs.edit().putString(KEY_ACTIVE_MODEL, value).apply()

    var textureQuality: String
        get() = prefs.getString(KEY_TEXTURE_QUALITY, "auto") ?: "auto"
        set(value) = prefs.edit().putString(KEY_TEXTURE_QUALITY, value).apply()

    var activeExpressions: Set<String>
        get() {
            val raw = prefs.getString(KEY_ACTIVE_EXPRESSIONS, null) ?: return emptySet()
            return try {
                val array = JSONArray(raw)
                buildSet {
                    for (i in 0 until array.length()) {
                        val value = array.optString(i)
                        if (value.isNotBlank()) add(value)
                    }
                }
            } catch (_: Exception) {
                emptySet()
            }
        }
        set(value) {
            val array = JSONArray()
            value.filter { it.isNotBlank() }.forEach { array.put(it) }
            prefs.edit().putString(KEY_ACTIVE_EXPRESSIONS, array.toString()).apply()
        }

    override var lastUpdateCheckAt: Long
        get() = prefs.getLong(KEY_UPDATE_LAST_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_UPDATE_LAST_CHECK, value).apply()

    override var updateBackoffUntil: Long
        get() = prefs.getLong(KEY_UPDATE_BACKOFF, 0L)
        set(value) = prefs.edit().putLong(KEY_UPDATE_BACKOFF, value).apply()

    override var updateEtag: String?
        get() = prefs.getString(KEY_UPDATE_ETAG, null)
        set(value) = prefs.edit().putString(KEY_UPDATE_ETAG, value).apply()

    override var cachedReleaseJson: String?
        get() = prefs.getString(KEY_UPDATE_CACHED_JSON, null)
        set(value) = prefs.edit().putString(KEY_UPDATE_CACHED_JSON, value).apply()

    override var updateMetadataEndpoint: String?
        get() = prefs.getString(KEY_UPDATE_METADATA_ENDPOINT, null)
        set(value) = prefs.edit().putString(KEY_UPDATE_METADATA_ENDPOINT, value).apply()

    override var pendingUpdateApkPath: String?
        get() = prefs.getString(KEY_PENDING_UPDATE_PATH, null)
        set(value) = prefs.edit().putString(KEY_PENDING_UPDATE_PATH, value).apply()

    override var pendingUpdateVersion: String?
        get() = prefs.getString(KEY_PENDING_UPDATE_VERSION, null)
        set(value) = prefs.edit().putString(KEY_PENDING_UPDATE_VERSION, value).apply()

    override var pendingUpdateSha256: String?
        get() = prefs.getString(KEY_PENDING_UPDATE_SHA256, null)
        set(value) = prefs.edit().putString(KEY_PENDING_UPDATE_SHA256, value).apply()

    override var pendingUpdateJson: String?
        get() = prefs.getString(KEY_PENDING_UPDATE_JSON, null)
        set(value) = prefs.edit().putString(KEY_PENDING_UPDATE_JSON, value).apply()

    override var awaitingInstallPermission: Boolean
        get() = prefs.getBoolean(KEY_AWAITING_INSTALL_PERMISSION, false)
        set(value) = prefs.edit().putBoolean(KEY_AWAITING_INSTALL_PERMISSION, value).apply()

    override fun clearPendingUpdate() {
        prefs.edit()
            .remove(KEY_PENDING_UPDATE_PATH)
            .remove(KEY_PENDING_UPDATE_VERSION)
            .remove(KEY_PENDING_UPDATE_SHA256)
            .remove(KEY_PENDING_UPDATE_JSON)
            .remove(KEY_AWAITING_INSTALL_PERMISSION)
            .apply()
    }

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
            // bound cache by chars since SharedPreferences loads the whole file in memory
            var budget = MAX_CACHE_CHARS
            val recent = ArrayDeque<ChatMessage>()
            for (message in messages.asReversed()) {
                if (message.pending || message.failed || message.text.isBlank()) continue
                if (recent.size >= MAX_CACHED_MESSAGES) break
                val cost = message.text.length.coerceAtMost(MAX_CACHED_TEXT) + 160
                if (cost > budget && recent.isNotEmpty()) break
                budget -= cost
                recent.addFirst(message)
            }
            recent.forEach { message ->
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
        private const val KEY_ACTIVE_MODEL = "active_model"
        private const val KEY_TEXTURE_QUALITY = "texture_quality"
        private const val KEY_ACTIVE_EXPRESSIONS = "active_expressions"
        private const val KEY_CHAT = "chat_cache"
        private const val KEY_UPDATE_LAST_CHECK = "public_update_last_check_at"
        private const val KEY_UPDATE_BACKOFF = "public_update_rate_limited_until"
        private const val KEY_UPDATE_ETAG = "public_update_etag"
        private const val KEY_UPDATE_METADATA_ENDPOINT = "public_update_metadata_endpoint"
        private const val KEY_UPDATE_CACHED_JSON = "public_update_cached_json"
        private const val KEY_PENDING_UPDATE_PATH = "pending_update_path"
        private const val KEY_PENDING_UPDATE_VERSION = "pending_update_version"
        private const val KEY_PENDING_UPDATE_SHA256 = "pending_update_sha256"
        private const val KEY_PENDING_UPDATE_JSON = "pending_update_json"
        private const val KEY_AWAITING_INSTALL_PERMISSION = "awaiting_install_permission"
        private const val MAX_CACHED_MESSAGES = 200
        private const val MAX_CACHED_TEXT = 16_000
        private const val MAX_CACHE_CHARS = 320_000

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
