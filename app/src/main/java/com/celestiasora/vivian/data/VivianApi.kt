package com.celestiasora.vivian.data

import com.celestiasora.vivian.ui.dataString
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

    /** Long file transfers must not die with the JSON client's 120s call cap. */
    private val downloads: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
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
                .post(body.toString().toRequestBody(JSON))
        )
        val token = JSONObject(response).optString("access_token")
        if (token.isBlank()) throw ApiException(401, dataString(settings.language, "err.signInFail"))
        return token
    }

    /** Creates an unconfirmed account and asks vivianAuth to send the email link. */
    fun signUp(email: String, password: String): String {
        val body = JSONObject().put("email", email).put("password", password)
        val response = execute(
            Request.Builder()
                .url("$authBase/api/auth/signup")
                .post(body.toString().toRequestBody(JSON))
        )
        // The service answers with a generic success message; keep the copy
        // localized and identical for new and existing addresses.
        if (JSONObject(response).optBoolean("ok", false)) {
            return dataString(settings.language, "err.verifySent")
        }
        return dataString(settings.language, "err.checkEmail")
    }

    /**
     * Confirms the stored bearer is still valid and, when vivianAuth exposes
     * the account, refreshes the cached email. Older deployments return only
     * `{ ok: true }`, in which case the cached email is kept.
     */
    fun currentUser(): AuthUser? {
        val response = execute(authorized("$authBase/api/me"))
        val root = JSONObject(response)
        if (!root.optBoolean("ok", false)) return null
        val user = root.optJSONObject("user")
        val email = user?.optString("email")?.takeIf { it.isNotBlank() } ?: settings.email
        val id = user?.optString("id")?.takeIf { it.isNotBlank() } ?: "session"
        return AuthUser(id = id, email = email)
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

    // ---------------------------------------------------------------- status

    /**
     * Status-board probes. A probe never throws for an HTTP error status — any
     * answered response proves the service is reachable. Only a network
     * failure (DNS, TLS, timeout) means "offline".
     */
    private fun probe(url: String): Int {
        val response = try {
            client.newCall(authorized(url).build()).execute()
        } catch (_: Exception) {
            throw ApiException(0, "offline")
        }
        return response.use { it.code }
    }

    /** Vercel API + the stored bearer session. */
    fun probeApi(): Int = probe("$apiBase/api/models")

    /** The Vercel API's data layer (Supabase-backed reads). */
    fun probeSupabase(): Int = probe("$apiBase/api/conversations?offset=0")

    /** vivianAuth on Cloudflare Workers. */
    fun probeCloudflare(): Int = probe("$authBase/api/me")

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
            throw ApiException(400, dataString(settings.language, "err.needTextOrImage"))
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
        android.util.Log.i(
            "VivianChat",
            "POST /api/chat imageAttached=${imageDataUrl != null} imageChars=${imageDataUrl?.length ?: 0}",
        )

        val response = retrying {
            execute(
                authorized("$apiBase/api/chat")
                    .post(body.toString().toRequestBody(JSON))
                    .header("Accept", "application/json")
            )
        }
        val root = JSONObject(response)
        val text = root.optString("text")
        if (text.isBlank()) throw ApiException(502, root.optString("error", dataString(settings.language, "err.noReply")))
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

    fun listConversations(offset: Int = 0): ConversationPage {
        val response = execute(authorized("$apiBase/api/conversations?offset=$offset"))
        val root = JSONObject(response)
        val array = root.optJSONArray("conversations") ?: JSONArray()
        val items = buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isBlank()) continue
                add(
                    ConversationSummary(
                        id = id,
                        title = item.optString("title", dataString(settings.language, "conv.untitled")),
                        updatedAt = item.optLong("updatedAt", 0L),
                    )
                )
            }
        }
        val next = root.optInt("nextOffset", 0).takeIf { !root.isNull("nextOffset") && it > offset }
        return ConversationPage(items, next)
    }

    /**
     * Reads a whole conversation. `/api/conversations?id=…` returns at most 100
     * messages per call plus a numeric `nextCursor`, so long conversations must
     * be walked to the end or the newest turns would be silently dropped.
     */
    fun readConversation(id: String): List<ChatMessage> {
        val messages = LinkedHashMap<String, ChatMessage>()
        var cursor = "0"
        var pages = 0
        while (pages < MAX_HISTORY_PAGES) {
            val response = execute(authorized("$apiBase/api/conversations?id=$id&after=$cursor"))
            val root = JSONObject(response)
            val array = root.optJSONArray("messages") ?: JSONArray()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val text = item.optString("text")
                if (text.isBlank()) continue
                val messageId = item.optString("id").ifBlank { "page${pages}_$index" }
                messages[messageId] = ChatMessage(
                    id = messageId,
                    role = if (item.optString("from") == "vivian") "assistant" else "user",
                    text = text,
                    timestamp = item.optString("timestamp"),
                )
            }
            val next = root.optString("nextCursor").takeIf {
                it.isNotBlank() && it.all(Char::isDigit) && it != cursor
            } ?: break
            cursor = next
            pages += 1
        }
        return messages.values.toList()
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

    fun getMemorySummary(): String {
        val response = execute(authorized("$apiBase/api/memory/consolidate"))
        return JSONObject(response).optString("summary")
    }

    fun generateMemorySummary(): String {
        val response = execute(
            authorized("$apiBase/api/memory/consolidate")
                .post(JSONObject().toString().toRequestBody(JSON))
        )
        return JSONObject(response).optString("summary")
    }

    fun saveMemorySummary(summary: String): String {
        val body = JSONObject().put("summary", summary)
        val response = execute(
            authorized("$apiBase/api/memory/consolidate")
                .patch(body.toString().toRequestBody(JSON))
        )
        return JSONObject(response).optString("summary")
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
                        label = item.optString("label", dataString(settings.language, "err.sceneDefault")),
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

    // ---------------------------------------------------------- live2d models

    /** `GET /api/models` — the packs this account can see, plus usage line. */
    fun getModels(): Pair<List<CloudModelPack>, String?> {
        val response = execute(authorized("$apiBase/api/models"))
        val root = JSONObject(response)
        val array = root.optJSONArray("packages")
            ?: root.optJSONArray("models")
            ?: JSONArray()
        val packs = buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isBlank()) continue
                val manifests = buildList {
                    val manifestArray = item.optJSONArray("manifests") ?: JSONArray()
                    for (m in 0 until manifestArray.length()) {
                        val manifest = manifestArray.optJSONObject(m) ?: continue
                        val path = manifest.optString("path").ifBlank {
                            manifest.optString("manifestPath")
                        }
                        if (path.isBlank()) continue
                        add(
                            CloudModelManifest(
                                path = path,
                                name = manifest.optString("name").ifBlank { path.substringAfterLast('/') },
                            )
                        )
                    }
                }
                add(
                    CloudModelPack(
                        id = id,
                        name = item.optString("name").ifBlank {
                            manifests.firstOrNull()?.name ?: id
                        },
                        byteSize = item.optLong("byteSize", 0),
                        scope = item.optString("scope").takeIf { it.isNotBlank() },
                        updatedAt = item.optString("updatedAt").takeIf { it.isNotBlank() },
                        manifests = manifests,
                    )
                )
            }
        }
        return packs to formatUsage(root.optJSONObject("usage"))
    }

    /** `GET /api/models/{id}` — presigned R2 blob URL + recorded byte size. */
    fun getModelDownload(packId: String): ModelDownloadTicket {
        val response = execute(authorized("$apiBase/api/models/$packId"))
        val root = JSONObject(response)
        val url = root.optString("url")
        if (url.isBlank()) throw ApiException(502, dataString(settings.language, "err.modelServiceDown"))
        return ModelDownloadTicket(
            url = url,
            byteSize = root.optLong("byteSize", 0),
        )
    }

    /**
     * Stream the package blob into [target], mirroring the web client's strict
     * size contract (1..0x20000000 recorded, and the stream must match it
     * exactly — a short download is corruption, not a "best effort").
     */
    fun downloadModelPackage(ticket: ModelDownloadTicket, target: File, onProgress: (Int) -> Unit) {
        if (ticket.byteSize < 1 || ticket.byteSize > MAX_PACKAGE_BYTES) {
            throw ApiException(502, dataString(settings.language, "err.invalidPackSize"))
        }
        val response = try {
            downloads.newCall(Request.Builder().url(ticket.url).get().build()).execute()
        } catch (_: Exception) {
            throw ApiException(0, dataString(settings.language, "err.downloadFail"))
        }
        response.use {
            if (!it.isSuccessful) throw parseError(it.code, runCatching { it.body.string() }.getOrDefault(""))
            val source = it.body.byteStream()
            var total = 0L
            var lastPercent = -1
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            target.outputStream().use { sink ->
                while (true) {
                    val read = source.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > ticket.byteSize) throw ApiException(502, dataString(settings.language, "err.downloadIncomplete"))
                    sink.write(buffer, 0, read)
                    val percent = ((total * 100) / ticket.byteSize).toInt()
                    if (percent != lastPercent) {
                        lastPercent = percent
                        onProgress(percent)
                    }
                }
            }
            if (total != ticket.byteSize) throw ApiException(502, dataString(settings.language, "err.downloadShort"))
        }
    }

    fun deleteModel(packId: String) {
        execute(authorized("$apiBase/api/models/$packId").delete())
    }

    /** `PATCH /api/models/preference` — [modelId] is `"{packId}:{manifestPath}"`. */
    fun setModelPreference(modelId: String) {
        val body = JSONObject().put("modelId", modelId)
        execute(authorized("$apiBase/api/models/preference").patch(body.toString().toRequestBody(JSON)))
    }

    /**
     * `POST /api/models` — open a draft pack with the recorded byte size and
     * its manifests, exactly like the web importer does before part uploads.
     */
    fun createModelUpload(byteSize: Long, manifests: List<CloudModelManifest>): ModelUploadDraft {
        val manifestJson = JSONArray()
        manifests.forEach { manifest ->
            manifestJson.put(
                JSONObject().put("path", manifest.path).put("name", manifest.name)
            )
        }
        val body = JSONObject().put("byteSize", byteSize).put("manifests", manifestJson)
        val root = JSONObject(
            execute(authorized("$apiBase/api/models").post(body.toString().toRequestBody(JSON)))
        )
        val id = root.optString("id").ifBlank { root.optJSONObject("pack")?.optString("id").orEmpty() }
        if (id.isBlank()) throw ApiException(502, dataString(settings.language, "err.storageUnavailable"))
        return ModelUploadDraft(id = id, byteSize = root.optLong("byteSize", byteSize))
    }

    /**
     * Upload a package zip through presigned part URLs — 16 MiB parts in
     * batches of 8 (`POST /api/models/{id}/parts?first=`), each PUT straight
     * to object storage, then `POST /api/models/{id}` to finalize.
     */
    fun uploadModelPackage(
        zip: File,
        packId: String,
        onProgress: (Int) -> Unit,
    ) {
        val partBytes = PART_BYTES
        val size = zip.length()
        val totalParts = ((size + partBytes - 1) / partBytes).toInt()
        var uploaded = 0L
        var lastPercent = -1
        for (first in 1..totalParts step 8) {
            val response = execute(
                authorized("$apiBase/api/models/$packId/parts?first=$first")
                    .post(ByteArray(0).toRequestBody(null))
            )
            val parts = JSONObject(response).optJSONArray("parts") ?: JSONArray()
            for (p in 0 until parts.length()) {
                val item = parts.optJSONObject(p) ?: continue
                val part = item.optInt("part", -1)
                val url = item.optString("url")
                if (part < 1 || url.isBlank()) continue
                val skip = (part - 1) * partBytes
                if (skip >= size) continue
                val length = minOf(partBytes, size - skip)
                val chunk = ByteArray(length.toInt())
                readSlice(zip, skip, chunk)
                val put = downloads.newCall(
                    Request.Builder()
                        .url(url)
                        .put(chunk.toRequestBody("application/octet-stream".toMediaType()))
                        .build()
                )
                try {
                    put.execute().use {
                        if (!it.isSuccessful) {
                            throw parseError(
                                it.code,
                                runCatching { it.body.string() }.getOrDefault(""),
                            )
                        }
                    }
                } catch (error: ApiException) {
                    throw error
                } catch (_: Exception) {
                    throw ApiException(0, dataString(settings.language, "err.uploadFail"))
                }
                uploaded += length
                val percent = ((uploaded * 100) / size).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(percent)
                }
            }
        }
    }

    /** `POST /api/models/{id}` — finalize the draft into a real pack. */
    fun finalizeModelUpload(packId: String): CloudModelPack {
        val root = JSONObject(
            execute(authorized("$apiBase/api/models/$packId").post(ByteArray(0).toRequestBody(null)))
        )
        val packJson = root.optJSONObject("pack") ?: root
        return CloudModelPack(
            id = packId,
            name = packJson.optString("name").ifBlank { packId },
            byteSize = packJson.optLong("byteSize", 0),
            scope = packJson.optString("scope").takeIf { it.isNotBlank() },
            manifests = emptyList(),
        )
    }

    fun loadImage(url: String): ByteArray {
        val target = if (url.startsWith("http")) url else absolute(url)
        val response = client.newCall(Request.Builder().url(target).get().build()).execute()
        response.use {
            if (!it.isSuccessful) throw ApiException(it.code, dataString(settings.language, "err.imageLoadFail"))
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
        val root = JSONObject(response)
        val text = root.optString("text")
            .ifBlank { root.optString("transcript") }
            .ifBlank { root.optString("transcription") }
            .ifBlank { root.optJSONObject("data")?.optString("text") ?: "" }
        return text.trim()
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
            if (bytes.isEmpty()) throw ApiException(502, dataString(settings.language, "err.ttsEmpty"))
            return bytes
        }
    }

    // ---------------------------------------------------------------- helpers

    private fun authorized(url: String): Request.Builder {
        val builder = Request.Builder().url(url)
        tokens.token()?.let { builder.header("Authorization", "Bearer $it") }
        return builder
    }

    /**
     * One transparent retry for a dropped connection or a transient 5xx. The
     * chat route stores turns by message id, so replaying the same request can
     * never duplicate a conversation turn.
     */
    private fun retrying(block: () -> String): String {
        var last: ApiException? = null
        for (attempt in 0..1) {
            try {
                return block()
            } catch (error: ApiException) {
                last = error
                if (attempt == 1 || error.status !in RETRYABLE_STATUS) throw error
                runCatching { Thread.sleep(700) }
            }
        }
        throw last ?: ApiException(0, dataString(settings.language, "err.connectFail"))
    }

    private fun execute(request: Request.Builder): String {
        val response = try {
            client.newCall(request.build()).execute()
        } catch (error: Exception) {
            throw ApiException(0, dataString(settings.language, "err.connectFail"))
        }
        response.use {
            val body = runCatching { it.body.string() }.getOrDefault("")
            if (!it.isSuccessful) throw parseError(it.code, body)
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
                dataString(settings.language, "err.sessionExpired")
            serverMessage?.contains("Invalid email or password", ignoreCase = true) == true ->
                dataString(settings.language, "err.badCredentials")
            serverMessage?.contains("Email not confirmed", ignoreCase = true) == true ->
                dataString(settings.language, "err.emailUnconfirmed")
            serverMessage?.contains("valid email", ignoreCase = true) == true ->
                dataString(settings.language, "err.badEmail")
            serverMessage?.contains("at least 8 characters", ignoreCase = true) == true ->
                dataString(settings.language, "err.shortPassword")
            code == "TURNSTILE" ->
                dataString(settings.language, "err.turnstile")
            code == "RATE_LIMITED" || status == 429 ->
                dataString(settings.language, "err.rateLimited")
            code == "SEARCH_UNAVAILABLE" ->
                dataString(settings.language, "err.searchDown")
            code == "CHAT_NOT_CONFIGURED" ->
                dataString(settings.language, "err.chatDown")
            code == "HISTORY_UNAVAILABLE" ->
                dataString(settings.language, "err.historyDown")
            status == 409 ->
                dataString(settings.language, "err.convDeleted")
            serverMessage?.contains("50 scenes", ignoreCase = true) == true ->
                dataString(settings.language, "err.scenesFull")
            serverMessage?.contains("scene label", ignoreCase = true) == true ->
                dataString(settings.language, "err.sceneLabel")
            serverMessage?.contains("under 8 MB", ignoreCase = true) == true ->
                dataString(settings.language, "err.imageSize")
            serverMessage?.contains("JPG, PNG, WebP or AVIF", ignoreCase = true) == true ->
                dataString(settings.language, "err.imageType")
            serverMessage?.contains("image or enter an image URL", ignoreCase = true) == true ->
                dataString(settings.language, "err.pickImage")
            serverMessage?.contains("Scene not found", ignoreCase = true) == true ->
                dataString(settings.language, "err.sceneNotFound")
            serverMessage?.contains("Scene changed", ignoreCase = true) == true ->
                dataString(settings.language, "err.sceneChanged")
            serverMessage?.contains("Scene image", ignoreCase = true) == true ||
                serverMessage?.contains("Scene storage", ignoreCase = true) == true ->
                dataString(settings.language, "err.sceneServiceDown")
            serverMessage?.contains("Invalid scene image", ignoreCase = true) == true ||
                serverMessage?.contains("Unsupported scene image", ignoreCase = true) == true ->
                dataString(settings.language, "err.badImage")
            serverMessage?.contains("Invalid memory", ignoreCase = true) == true ->
                dataString(settings.language, "err.memoryLength")
            serverMessage?.contains("Memory database", ignoreCase = true) == true ->
                dataString(settings.language, "err.memoryDbDown")
            serverMessage?.contains("Invalid model size", ignoreCase = true) == true ||
                serverMessage?.contains("Invalid model3", ignoreCase = true) == true ->
                dataString(settings.language, "err.badModelPack")
            serverMessage?.contains("Could not download this model", ignoreCase = true) == true ||
                serverMessage?.contains("Model download", ignoreCase = true) == true ->
                dataString(settings.language, "err.modelDownloadFail")
            serverMessage?.contains("Model not found", ignoreCase = true) == true ->
                dataString(settings.language, "err.modelNotFound")
            serverMessage?.contains("Cloud storage", ignoreCase = true) == true ->
                dataString(settings.language, "err.storageUnavailable")
            else -> null
        }
        val message = mapped ?: serverMessage ?: when (status) {
            0 -> dataString(settings.language, "err.connectFail")
            401 -> dataString(settings.language, "err.sessionExpired")
            403 -> dataString(settings.language, "err.forbidden")
            404 -> dataString(settings.language, "err.notFound")
            429 -> dataString(settings.language, "err.rateLimited")
            503 -> dataString(settings.language, "err.unavailable")
            else -> dataString(settings.language, "err.genericCode").format(status)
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

    private fun readSlice(file: File, skip: Long, sink: ByteArray) {
        file.inputStream().use { input ->
            var toSkip = skip
            while (toSkip > 0) {
                val skipped = input.skip(toSkip)
                if (skipped <= 0) break
                toSkip -= skipped
            }
            var filled = 0
            while (filled < sink.size) {
                val read = input.read(sink, filled, sink.size - filled)
                if (read == -1) break
                filled += read
            }
            if (filled < sink.size) throw ApiException(502, dataString(settings.language, "err.readFail"))
        }
    }

    /** Best-effort read of the "Models + scenes" quota line from usage. */
    private fun formatUsage(usage: JSONObject?): String? {
        usage ?: return null
        val section = usage.optJSONObject("live2d") ?: usage
        val used = section.optLong("usedBytes", section.optLong("used", -1L))
        val quota = section.optLong("quotaBytes", section.optLong("quota", section.optLong("limitBytes", -1L)))
        if (used < 0 || quota <= 0) return null
        return "${bytesLabel(used)} / ${bytesLabel(quota)}"
    }

    private fun bytesLabel(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> String.format(java.util.Locale.US, "%.2f GB", bytes / 1073741824.0)
        bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0)
        else -> "$bytes B"
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
        val SPEECH_LANGUAGES = setOf("th", "en", "ja", "ko", "zh")

        /** `/api/conversations` pages 100 messages at a time; cap the walk. */
        private const val MAX_HISTORY_PAGES = 30

        /** Web contract: model package blobs are 1 byte .. 512 MiB. */
        private const val MAX_PACKAGE_BYTES = 0x20000000L

        /** Web contract: upload parts are 16 MiB each. */
        private const val PART_BYTES = 0x1000000L

        /** Network drop (0) plus provider hiccups that are safe to replay. */
        private val RETRYABLE_STATUS = setOf(0, 502, 503)
    }
}
