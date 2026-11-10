package com.celestiasora.vivian.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Thin client for Vivian's existing secured Vercel API + the vivianAuth
 * sign-in service. All provider keys stay server-side; the app only holds the
 * user's opaque bearer session.
 */
class VivianApi(
    private val settings: SettingsStore,
    private val tokens: SecureTokenStore,
) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val apiBase get() = settings.baseUrl.trimEnd('/')
    private val authBase get() = settings.authUrl.trimEnd('/')

    // ------------------------------------------------------------------ auth

    fun signIn(email: String, password: String): String {
        val body = JSONObject().put("email", email).put("password", password)
        val response = execute(
            Request.Builder()
                .url("$authBase/api/auth/signin")
                .post(body.toString().toRequestBody(JSON)),
            translateAuthErrors = true,
        )
        val token = JSONObject(response).optString("access_token")
        if (token.isBlank()) throw ApiException(401, "เข้าสู่ระบบไม่สำเร็จ ลองอีกครั้งนะคะ")
        return token
    }

    /** Creates an unconfirmed account and asks vivianAuth to send the email link. */
    fun signUp(email: String, password: String): String {
        val body = JSONObject().put("email", email).put("password", password)
        val response = execute(
            Request.Builder()
                .url("$authBase/api/auth/signup")
                .post(body.toString().toRequestBody(JSON)),
            translateAuthErrors = true,
        )
        return JSONObject(response).optString("message", "ตรวจอีเมลเพื่อยืนยันบัญชีของคุณ")
    }

    fun currentUser(): AuthUser? {
        val response = execute(authorized("$authBase/api/me"))
        val root = JSONObject(response)
        if (!root.optBoolean("ok", false)) return null
        return AuthUser(id = "session", email = settings.email)
    }

    fun logout() {
        runCatching {
            execute(
                authorized("$authBase/api/logout").post(JSONObject().toString().toRequestBody(JSON))
            )
        }
    }

    fun validateSession() {
        getVoicePreferences()
    }

    // ------------------------------------------------------------------ chat

    fun chat(
        messages: List<ChatMessage>,
        conversationId: String,
        conversationTitle: String,
        conversationCreate: Boolean,
        userMessageId: String,
        assistantMessageId: String,
        language: String,
        customInstructions: String,
        imageDataUrl: String?,
    ): ChatResult {
        val payload = JSONArray()
        messages.forEach { message ->
            if (message.text.isBlank()) return@forEach
            payload.put(
                JSONObject()
                    .put("role", if (message.role == "assistant") "assistant" else "user")
                    .put("content", message.text)
            )
        }
        if (payload.length() == 0 && imageDataUrl == null) {
            throw ApiException(400, "พิมพ์ข้อความหรือแนบรูปก่อนนะคะ")
        }
        val body = JSONObject()
            .put("mode", "chat")
            .put("conversationId", conversationId)
            .put("conversationCreate", conversationCreate)
            .put("conversationTitle", conversationTitle.ifBlank { "Daily Talk" })
            .put("userMessageId", userMessageId)
            .put("assistantMessageId", assistantMessageId)
            .put("messages", payload)
            .put("language", language)
            .put("character", "Miss")
        if (customInstructions.isNotBlank()) body.put("customInstructions", customInstructions)
        if (imageDataUrl != null) body.put("image", imageDataUrl)

        val response = execute(
            authorized("$apiBase/api/chat")
                .post(body.toString().toRequestBody(JSON))
                .header("Accept", "application/json")
        )
        val root = JSONObject(response)
        val text = root.optString("text")
        if (text.isBlank()) throw ApiException(502, root.optString("error", "Vivian ยังตอบไม่ได้ตอนนี้"))
        val scene = root.optJSONObject("scene")
        val sceneId = if (scene?.optBoolean("change") == true) scene.optString("id").takeIf { it.isNotBlank() } else null
        return ChatResult(
            text = text,
            sceneId = sceneId,
            memories = parseMemories(root.optJSONArray("memories")),
            companion = parseCompanion(root.optJSONObject("companion")),
        )
    }

    // ---------------------------------------------------------- conversations

    fun listConversations(offset: Int = 0): List<ConversationSummary> {
        val response = execute(authorized("$apiBase/api/conversations?offset=$offset"))
        val array = JSONObject(response).optJSONArray("conversations") ?: JSONArray()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(
                    ConversationSummary(
                        id = item.optString("id"),
                        title = item.optString("title", "บทสนทนา"),
                        updatedAt = item.optLong("updatedAt", 0L),
                    )
                )
            }
        }
    }

    fun readConversation(id: String): List<ChatMessage> {
        val response = execute(authorized("$apiBase/api/conversations?id=$id"))
        val array = JSONObject(response).optJSONArray("messages") ?: JSONArray()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val text = item.optString("text")
                if (text.isBlank()) continue
                add(
                    ChatMessage(
                        id = item.optString("id"),
                        role = if (item.optString("from") == "vivian") "assistant" else "user",
                        text = text,
                        timestamp = item.optString("timestamp"),
                    )
                )
            }
        }
    }

    fun deleteConversation(id: String) {
        execute(authorized("$apiBase/api/conversations?id=$id").delete())
    }

    // ---------------------------------------------------------------- memory

    fun getMemory(): Pair<List<MemoryItem>, CompanionSnapshot?> {
        val response = execute(authorized("$apiBase/api/memory"))
        val root = JSONObject(response)
        return parseMemories(root.optJSONArray("memories")) to parseCompanion(root.optJSONObject("companion"))
    }

    fun saveMemory(id: Int?, text: String, category: String, importance: Int): MemoryItem? {
        val body = JSONObject()
            .put("memory", text)
            .put("category", category)
            .put("importance", importance)
        if (id != null) body.put("id", id)
        val response = execute(
            authorized("$apiBase/api/memory")
                .method(if (id == null) "POST" else "PATCH", body.toString().toRequestBody(JSON))
        )
        return parseMemory(JSONObject(response).optJSONObject("memory"))
    }

    fun deleteMemory(id: Int) {
        val body = JSONObject().put("scope", "memory").put("id", id)
        execute(authorized("$apiBase/api/memory").delete(body.toString().toRequestBody(JSON)))
    }

    fun resetCompanion() {
        val body = JSONObject().put("scope", "all")
        execute(authorized("$apiBase/api/memory").delete(body.toString().toRequestBody(JSON)))
    }

    // ---------------------------------------------------------------- scenes

    fun getScenes(): Pair<List<SceneItem>, String?> {
        val response = execute(authorized("$apiBase/api/scenes"))
        val root = JSONObject(response)
        val array = root.optJSONArray("scenes") ?: JSONArray()
        val scenes = buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isBlank()) continue
                add(
                    SceneItem(
                        id = id,
                        label = item.optString("label", "ฉาก"),
                        imageUrl = absolute(item.optString("imageUrl")),
                        thumbnailUrl = absolute(item.optString("thumbnailUrl")),
                        updatedAt = item.optString("updatedAt").takeIf { it.isNotBlank() },
                    )
                )
            }
        }
        val activeId = root.optJSONObject("preferences")
            ?.optString("activeSceneId")
            ?.takeIf { it.isNotBlank() }
        return scenes to activeId
    }

    fun getActiveSceneId(): String? {
        val response = execute(authorized("$apiBase/api/scenes"))
        return JSONObject(response).optJSONObject("preferences")
            ?.optString("activeSceneId")
            ?.takeIf { it.isNotBlank() }
    }

    fun selectScene(id: String?) {
        val body = JSONObject().put("activeSceneId", id ?: JSONObject.NULL)
        execute(
            authorized("$apiBase/api/scenes/preferences")
                .patch(body.toString().toRequestBody(JSON))
        )
    }

    fun addSceneFromUrl(label: String, url: String) {
        val body = JSONObject().put("label", label).put("url", url)
        execute(
            authorized("$apiBase/api/scenes")
                .post(body.toString().toRequestBody(JSON))
        )
    }

    fun uploadScene(label: String, bytes: ByteArray, mimeType: String, fileName: String) {
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("label", label)
            .addFormDataPart("image", fileName, bytes.toRequestBody(mimeType.toMediaType()))
            .build()
        execute(authorized("$apiBase/api/scenes").post(multipart))
    }

    fun deleteScene(id: String) {
        execute(authorized("$apiBase/api/scenes/$id").delete())
    }

    fun loadImage(url: String): ByteArray {
        val target = if (url.startsWith("http")) url else absolute(url)
        val response = client.newCall(Request.Builder().url(target).get().build()).execute()
        response.use {
            if (!it.isSuccessful) throw ApiException(it.code, "โหลดรูปไม่สำเร็จ")
            return it.body.bytes()
        }
    }

    // ----------------------------------------------------------- voice/voice

    fun getVoicePreferences(): VoicePreferences {
        val response = execute(authorized("$apiBase/api/voice/preferences"))
        val root = JSONObject(response)
        return VoicePreferences(
            voiceId = root.optString("voiceId"),
            speechLanguage = root.optString("speechLanguage", "th"),
            speakingSpeed = if (root.has("speakingSpeed")) root.optDouble("speakingSpeed").toFloat() else null,
        )
    }

    fun setSpeechLanguage(language: String) {
        val body = JSONObject().put("speechLanguage", language)
        execute(authorized("$apiBase/api/voice/preferences").patch(body.toString().toRequestBody(JSON)))
    }

    fun getCustomInstructions(): String {
        val response = execute(authorized("$apiBase/api/custom-instructions"))
        return JSONObject(response).optString("customInstructions")
    }

    fun setCustomInstructions(text: String) {
        val body = JSONObject().put("customInstructions", text)
        execute(authorized("$apiBase/api/custom-instructions").patch(body.toString().toRequestBody(JSON)))
    }

    fun speechToText(file: File, language: String): String {
        val languagePart = if (language in SPEECH_LANGUAGES) language else null
        val builder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "vivian-recording.wav", file.readBytes().toRequestBody("audio/wav".toMediaType()))
        if (languagePart != null) builder.addFormDataPart("language", languagePart)
        val response = execute(authorized("$apiBase/api/stt").post(builder.build()))
        return JSONObject(response).optString("text").trim()
    }

    fun textToSpeech(text: String, language: String, voiceId: String?): ByteArray {
        val body = JSONObject()
            .put("text", text)
            .put("language", language)
        if (!voiceId.isNullOrBlank()) body.put("voiceId", voiceId)
        val response = client.newCall(
            authorized("$apiBase/api/tts").post(body.toString().toRequestBody(JSON)).build()
        ).execute()
        response.use {
            if (!it.isSuccessful) {
                val raw = runCatching { it.body.string() }.getOrDefault("")
                throw parseError(it.code, raw)
            }
            val bytes = it.body.bytes()
            if (bytes.isEmpty()) throw ApiException(502, "Vivian ยังพูดไม่ได้ตอนนี้")
            return bytes
        }
    }

    // ---------------------------------------------------------------- helpers

    private fun authorized(url: String): Request.Builder {
        val builder = Request.Builder().url(url)
        tokens.token()?.let { builder.header("Authorization", "Bearer $it") }
        return builder
    }

    private fun execute(request: Request.Builder, translateAuthErrors: Boolean = false): String {
        val response = try {
            client.newCall(request.build()).execute()
        } catch (error: Exception) {
            throw ApiException(0, "เชื่อมต่อ Vivian ไม่ได้ ตรวจสอบอินเทอร์เน็ตแล้วลองใหม่นะคะ")
        }
        response.use {
            val body = runCatching { it.body.string() }.getOrDefault("")
            if (!it.isSuccessful) {
                val parsed = parseError(it.code, body)
                throw if (translateAuthErrors && parsed.code == "TURNSTILE") {
                    ApiException(400, parsed.message, "TURNSTILE")
                } else parsed
            }
            return body
        }
    }

    private fun parseError(status: Int, body: String): ApiException {
        val root = runCatching { JSONObject(body) }.getOrNull()
        val serverMessage = root?.optString("error")?.takeIf { it.isNotBlank() }
        var code = root?.optString("code")?.takeIf { it.isNotBlank() }
        if (serverMessage?.contains("Bot check", ignoreCase = true) == true) code = "TURNSTILE"
        val mapped = when {
            code == "AUTH_REQUIRED" || serverMessage.equals("Please sign in", ignoreCase = true) ->
                "เซสชันหมดอายุ กรุณาเข้าสู่ระบบใหม่"
            serverMessage?.contains("Invalid email or password", ignoreCase = true) == true ->
                "อีเมลหรือรหัสผ่านไม่ถูกต้อง"
            serverMessage?.contains("Email not confirmed", ignoreCase = true) == true ->
                "ยังไม่ได้ยืนยันอีเมล กรุณายืนยันแล้วเข้าสู่ระบบอีกครั้ง"
            code == "TURNSTILE" ->
                "เซิร์ฟเวอร์เปิดระบบกันบอตอยู่ ใช้วิธีวางโทเคนแทนได้นะคะ"
            else -> null
        }
        val message = mapped ?: serverMessage ?: when (status) {
            0 -> "เชื่อมต่อ Vivian ไม่ได้ ตรวจสอบอินเทอร์เน็ตแล้วลองใหม่นะคะ"
            401 -> "เซสชันหมดอายุ กรุณาเข้าสู่ระบบใหม่"
            403 -> "บัญชีนี้ไม่ได้รับอนุญาตให้เข้าใช้งาน"
            404 -> "ไม่พบข้อมูลที่ต้องการ"
            429 -> "ช้าไปนิดนึงนะคะ ลองอีกครั้งในอีกสักครู่"
            503 -> "Vivian ยังไม่พร้อมใช้งานชั่วคราว"
            else -> "เกิดข้อผิดพลาด ($status) ลองอีกครั้งนะคะ"
        }
        return ApiException(status, message, code)
    }

    private fun parseCompanion(json: JSONObject?): CompanionSnapshot? {
        json ?: return null
        fun read(key: String, fallback: Int): Int =
            if (json.has(key)) json.optInt(key, fallback) else json.optInt(camel(key), fallback)
        return CompanionSnapshot(
            affinity = read("affinity", 22),
            trust = read("trust", 18),
            familiarity = read("familiarity", 8),
            mood = json.optString("mood", "calm").ifBlank { "calm" },
            moodIntensity = read("mood_intensity", json.optInt("moodIntensity", 35)),
        )
    }

    private fun camel(value: String): String {
        val parts = value.split('_')
        return parts.first() + parts.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercase) }
    }

    private fun parseMemories(array: JSONArray?): List<MemoryItem> {
        array ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                parseMemory(array.optJSONObject(index))?.let(::add)
            }
        }
    }

    private fun parseMemory(json: JSONObject?): MemoryItem? {
        json ?: return null
        val text = json.optString("memory")
        if (text.isBlank()) return null
        return MemoryItem(
            id = json.optInt("id", -1),
            memory = text,
            category = json.optString("category", "general"),
            importance = json.optInt("importance", 3).coerceIn(1, 5),
            updatedAt = json.optString("updated_at").takeIf { it.isNotBlank() },
        )
    }

    private fun absolute(url: String): String =
        if (url.isBlank() || url.startsWith("http")) url else apiBase + url

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
        val SPEECH_LANGUAGES = setOf("th", "en", "ja", "ko", "zh")
    }
}
