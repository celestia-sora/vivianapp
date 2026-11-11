package com.celestiasora.vivian.ui

import android.app.Application
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.celestiasora.vivian.data.ApiException
import com.celestiasora.vivian.data.Attachment
import com.celestiasora.vivian.data.ChatMessage
import com.celestiasora.vivian.data.CompanionSnapshot
import com.celestiasora.vivian.data.ConversationSummary
import com.celestiasora.vivian.data.CloudModelPack
import com.celestiasora.vivian.data.Live2dStore
import com.celestiasora.vivian.data.LocalModelPack
import com.celestiasora.vivian.data.MemoryItem
import com.celestiasora.vivian.data.SceneItem
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.SecureTokenStore
import com.celestiasora.vivian.data.SettingsStore
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.data.VivianApi
import com.celestiasora.vivian.media.AudioRecorder
import com.celestiasora.vivian.media.ImageTools
import com.celestiasora.vivian.media.SpeechText
import com.celestiasora.vivian.media.TtsPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID
import java.io.File

/** One entry of the status board: `checking`, `ok` or `down` plus a hint line. */
data class CloudService(
    val status: String = "checking",
    val detail: String? = null,
)

data class AppState(
    val booting: Boolean = true,
    val token: String? = null,
    val email: String = "",
    val baseUrl: String = SettingsStore.DEFAULT_BASE_URL,
    val authUrl: String = SettingsStore.DEFAULT_AUTH_URL,
    val language: String = "th",
    val muted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val screen: Screen = Screen.CHAT,
    // Live status-board probes (Vercel API, Supabase data layer, Cloudflare auth).
    val vercelStatus: CloudService = CloudService(),
    val supabaseStatus: CloudService = CloudService(),
    val cloudflareStatus: CloudService = CloudService(),
    val conversations: List<ConversationSummary> = emptyList(),
    val cloudIds: Set<String> = emptySet(),
    val conversationId: String = "",
    val conversationTitle: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val attachment: Attachment? = null,
    val sending: Boolean = false,
    val recording: Boolean = false,
    val recordSeconds: Int = 0,
    val audioLevel: Float = 0f,
    val transcribing: Boolean = false,
    val speaking: Boolean = false,
    val ttsAmplitude: Float = 0f,
    val loadingConversations: Boolean = false,
    val loadingMessages: Boolean = false,
    val memories: List<MemoryItem> = emptyList(),
    val companion: CompanionSnapshot? = null,
    val memoriesLoaded: Boolean = false,
    val loadingMemories: Boolean = false,
    val memorySummary: String? = null,
    val loadingMemorySummary: Boolean = false,
    val generatingSummary: Boolean = false,
    val savingSummary: Boolean = false,
    val previewConversationId: String? = null,
    val previewConversationTitle: String = "",
    val previewMessages: List<ChatMessage> = emptyList(),
    val loadingPreview: Boolean = false,
    val scenes: List<SceneItem> = emptyList(),
    val activeSceneId: String? = null,
    val loadingScenes: Boolean = false,
    val customInstructions: String = "",
    val savingInstructions: Boolean = false,
    val resetting: Boolean = false,
    // Live2D model packages synced from cloud storage (R2 blobs).
    val models: List<CloudModelPack> = emptyList(),
    val loadingModels: Boolean = false,
    val syncingModelId: String? = null,
    val modelSyncProgress: Int = 0,
    val activeModelId: String? = null,
    val syncedModelPacks: Map<String, LocalModelPack> = emptyMap(),
    val modelUsage: String? = null,
    val uploadingModel: Boolean = false,
    val modelUploadProgress: Int = 0,
    val textureQuality: String = "auto",
    val activeExpressions: Set<String> = emptySet(),
    val stageResetKey: Int = 0,
    val signingIn: Boolean = false,
    val authError: String? = null,
    val errorBanner: String? = null,
    val lastFailedText: String? = null,
    val toast: String? = null,
)

class VivianViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = SettingsStore(app)
    private val tokens = SecureTokenStore(app)
    private val api = VivianApi(settings, tokens)
    private val live2d = Live2dStore(app)
    private val recorder = AudioRecorder(app)
    private val tts = TtsPlayer(app)
    private val thumbnails = LruCache<String, ImageBitmap>(32)
    private val backgrounds = LruCache<String, ImageBitmap>(4)

    private var recordTicker: Job? = null
    private var persistJob: Job? = null
    private var backgroundJob: Job? = null

    /** Cursor for `/api/conversations`; null means the last page is loaded. */
    private var conversationOffset: Int? = null

    private val _state = MutableStateFlow(
        AppState(
            baseUrl = settings.baseUrl,
            authUrl = settings.authUrl,
            language = settings.language,
            muted = settings.muted,
            themeMode = parseTheme(settings.themeMode),
            customInstructions = settings.cachedInstructions,
            activeSceneId = settings.activeSceneId,
            activeModelId = settings.activeModelId,
            syncedModelPacks = live2d.syncedPacks(),
            textureQuality = settings.textureQuality,
            activeExpressions = settings.activeExpressions,
        )
    )
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _background = MutableStateFlow<ImageBitmap?>(null)
    val background: StateFlow<ImageBitmap?> = _background.asStateFlow()

    init {
        recorder.onAmplitude = { amp ->
            _state.update { it.copy(audioLevel = amp) }
        }
        viewModelScope.launch {
            tts.speaking.collect { speaking -> _state.update { it.copy(speaking = speaking) } }
        }
        viewModelScope.launch {
            tts.amplitude.collect { amplitude -> _state.update { it.copy(ttsAmplitude = amplitude) } }
        }
        viewModelScope.launch { boot() }
    }

    // ------------------------------------------------------------------ boot

    private suspend fun boot() {
        val token = tokens.token()
        if (token.isNullOrBlank()) {
            _state.update { it.copy(booting = false) }
            return
        }
        val cache = settings.loadChat()
        if (cache != null) {
            _state.update {
                it.copy(
                    token = token,
                    email = settings.email,
                    conversationId = cache.conversationId,
                    conversationTitle = cache.title,
                    messages = cache.messages,
                    booting = false,
                )
            }
        } else {
            _state.update { it.copy(token = token, email = settings.email, booting = false) }
            startNewConversationInternal()
        }
        hydrate()
    }

    private suspend fun hydrate() {
        try {
            val prefs = withContext(Dispatchers.IO) { api.getVoicePreferences() }
            val language = prefs.speechLanguage.takeIf { it in LANGUAGES }
            if (language != null) {
                settings.language = language
                _state.update { it.copy(language = language) }
            }
            settings.voiceId = prefs.voiceId
        } catch (error: ApiException) {
            if (error.status == 401 || error.status == 403) {
                forceSignOut(error.message)
                return
            }
        } catch (_: Exception) {
            // Offline: the cached session stays usable.
        }
        try {
            val instructions = withContext(Dispatchers.IO) { api.getCustomInstructions() }
            settings.cachedInstructions = instructions
            _state.update { it.copy(customInstructions = instructions) }
        } catch (_: Exception) {
            // Keep the last cached instructions.
        }
        try {
            // Google sign-in arrives through a deep link that cannot carry the
            // email, so ask vivianAuth who the session belongs to.
            val user = withContext(Dispatchers.IO) { api.currentUser() }
            val email = user?.email?.trim().orEmpty()
            if (email.isNotBlank() && email != settings.email) {
                settings.email = email
                _state.update { it.copy(email = email) }
            }
        } catch (error: ApiException) {
            if (error.status == 401) {
                forceSignOut(error.message)
                return
            }
        } catch (_: Exception) {
            // Offline: keep the cached account label.
        }
        // The three warm-up reads are independent; run them together so a cold
        // start costs one round trip instead of three.
        coroutineScope {
            launch { refreshConversationsInternal() }
            launch { refreshMemoriesInternal() }
            launch { refreshScenesInternal() }
            launch { autoSyncActiveModel() }
        }
    }

    // ------------------------------------------------------------------ auth

    fun signIn(email: String, password: String) {
        if (_state.value.signingIn) return
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            _state.update { it.copy(authError = tr("toast.enterEmailPassword")) }
            return
        }
        _state.update { it.copy(signingIn = true, authError = null) }
        viewModelScope.launch {
            try {
                val token = withContext(Dispatchers.IO) { api.signIn(cleanEmail, password) }
                tokens.save(token)
                settings.email = cleanEmail
                _state.update {
                    it.copy(token = token, email = cleanEmail, signingIn = false, authError = null, booting = false)
                }
                val cache = settings.loadChat()
                if (cache != null && cache.conversationId.isNotBlank()) {
                    _state.update {
                        it.copy(
                            conversationId = cache.conversationId,
                            conversationTitle = cache.title,
                            messages = cache.messages,
                        )
                    }
                } else {
                    startNewConversationInternal()
                }
                hydrate()
            } catch (error: Exception) {
                _state.update { it.copy(signingIn = false, authError = readable(error)) }
            }
        }
    }

    fun signUp(email: String, password: String) {
        if (_state.value.signingIn) return
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 8) {
            _state.update { it.copy(authError = tr("toast.enterEmailPassword8")) }
            return
        }
        _state.update { it.copy(signingIn = true, authError = null) }
        viewModelScope.launch {
            try {
                val message = withContext(Dispatchers.IO) { api.signUp(cleanEmail, password) }
                _state.update { it.copy(signingIn = false, toast = message) }
            } catch (error: Exception) {
                _state.update { it.copy(signingIn = false, authError = readable(error)) }
            }
        }
    }

    fun useToken(raw: String) {
        val token = raw.trim().removePrefix("Bearer ").trim()
        if (token.isBlank()) {
            _state.update { it.copy(authError = tr("toast.pasteToken")) }
            return
        }
        tokens.save(token)
        _state.update {
            it.copy(
                token = token,
                email = settings.email,
                booting = false,
                authError = null,
                signingIn = false,
            )
        }
        val cache = settings.loadChat()
        if (cache != null) {
            _state.update {
                it.copy(
                    conversationId = cache.conversationId,
                    conversationTitle = cache.title,
                    messages = cache.messages,
                )
            }
        } else {
            startNewConversationInternal()
        }
        viewModelScope.launch { hydrate() }
    }

    fun handleDeepLink(uriString: String) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        val queryToken = uri.getQueryParameter("token")
        val fragment = uri.fragment?.split('&').orEmpty()
        val fragmentToken = fragment
            .firstOrNull { it.startsWith("token=") }
            ?.substringAfter('=')
            ?.let { Uri.decode(it) }
        val token = (queryToken ?: fragmentToken)?.trim().orEmpty()
        if (token.isNotBlank()) {
            useToken(token)
            return
        }
        // vivianAuth reports native Google failures as #error=<code>.
        val error = fragment
            .firstOrNull { it.startsWith("error=") }
            ?.substringAfter('=')
            ?.let { Uri.decode(it) }
            ?.trim()
        if (!error.isNullOrBlank()) {
            _state.update {
                it.copy(
                    signingIn = false,
                    authError = when (error) {
                        "oauth_failed" -> tr("toast.googleFailed")
                        "auth_unavailable" -> tr("toast.serviceDown")
                        else -> trf("toast.googleFailedCode", error)
                    },
                )
            }
        }
    }

    fun signOut() {
        tts.stop()
        recorder.cancel()
        recordTicker?.cancel()
        persistJob?.cancel()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { runCatching { api.logout() } }
            tokens.clear()
            settings.clearChat()
            conversationOffset = null
            _background.value = null
            _state.update {
                AppState(
                    baseUrl = it.baseUrl,
                    authUrl = it.authUrl,
                    language = it.language,
                    muted = it.muted,
                    themeMode = it.themeMode,
                    customInstructions = it.customInstructions,
                    booting = false,
                )
            }
        }
    }

    private fun forceSignOut(message: String) {
        tts.stop()
        recorder.cancel()
        recordTicker?.cancel()
        // A queued cache write would otherwise restore the signed-out chat.
        persistJob?.cancel()
        tokens.clear()
        settings.clearChat()
        conversationOffset = null
        _background.value = null
        _state.update {
            it.copy(
                token = null,
                booting = false,
                signingIn = false,
                sending = false,
                recording = false,
                transcribing = false,
                authError = message,
                messages = emptyList(),
                conversations = emptyList(),
                cloudIds = emptySet(),
            )
        }
    }

    // ------------------------------------------------------------------ chat

    fun updateInput(value: String) = _state.update { it.copy(input = value) }

    fun send() {
        val current = _state.value
        if (current.sending || current.token == null) return
        val text = current.input.trim()
        val attachment = current.attachment
        if (text.isEmpty() && attachment == null) return
        android.util.Log.d(
            "VivianChat",
            "send() called: text='$text', imageAttached=${attachment != null}, imageChars=${attachment?.dataUrl?.length ?: 0}, history=${current.messages.size} msgs, conversationId=${current.conversationId}",
        )

        val conversationId = current.conversationId.ifBlank { UUID.randomUUID().toString() }
        val create = conversationId !in current.cloudIds
        val titleSource = if (text.isBlank()) tr("chat.imageWord") else text
        val title = current.conversationTitle.ifBlank {
            titleSource.replace('\n', ' ').trim().take(60).ifBlank { "Daily Talk" }
        }
        val userMessageId = UUID.randomUUID().toString()
        val assistantMessageId = UUID.randomUUID().toString()
        val userMessage = ChatMessage(
            id = userMessageId,
            role = "user",
            text = text.ifBlank { tr("chat.imageSent") },
            timestamp = Instant.now().toString(),
            hasImage = attachment != null,
        )
        val pending = ChatMessage(
            id = assistantMessageId,
            role = "assistant",
            text = "",
            timestamp = Instant.now().toString(),
            pending = true,
        )
        val nextMessages = current.messages + userMessage + pending
        _state.update {
            it.copy(
                conversationId = conversationId,
                conversationTitle = title,
                messages = nextMessages,
                input = "",
                attachment = null,
                sending = true,
                errorBanner = null,
                lastFailedText = null,
                screen = Screen.CHAT,
            )
        }
        persist()

        viewModelScope.launch {
            try {
                val history = nextMessages.filterNot { it.pending || it.failed }
                android.util.Log.d("VivianChat", "Sending ${history.size} msgs to API. Last user: '${history.lastOrNull { it.role == "user" }?.text?.take(80)}'")
                val result = withContext(Dispatchers.IO) {
                    api.chat(
                        messages = history,
                        conversationId = conversationId,
                        conversationTitle = title,
                        conversationCreate = create,
                        userMessageId = userMessageId,
                        assistantMessageId = assistantMessageId,
                        language = current.language,
                        customInstructions = current.customInstructions,
                        imageDataUrl = attachment?.dataUrl,
                    )
                }
                _state.update { state ->
                    val replaced = state.messages.map { message ->
                        if (message.id == assistantMessageId) {
                            message.copy(text = result.text, pending = false, timestamp = Instant.now().toString())
                        } else {
                            message
                        }
                    }
                    state.copy(
                        messages = replaced,
                        sending = false,
                        cloudIds = state.cloudIds + conversationId,
                        conversationTitle = title,
                        memories = result.memories.ifEmpty { state.memories },
                        companion = result.companion ?: state.companion,
                        conversations = upsertConversation(state.conversations, conversationId, title),
                    )
                }
                if (result.sceneId != null && result.sceneId != current.activeSceneId) {
                    applySceneFromServer(result.sceneId)
                }
                persist()
                android.util.Log.d("VivianChat", "API reply: '${result.text.take(120)}'")
                speak(result.text)
            } catch (error: Exception) {
                if (signOutIfAuth(error)) return@launch
                _state.update { state ->
                    state.copy(
                        messages = state.messages
                            .filterNot { it.pending }
                            .map { if (it.id == userMessageId) it.copy(failed = true) else it },
                        sending = false,
                        errorBanner = readable(error),
                        lastFailedText = text.ifBlank { tr("chat.imageSent") },
                    )
                }
                persist()
            }
        }
    }

    fun retryLast() {
        val text = _state.value.lastFailedText ?: return
        _state.update {
            it.copy(
                messages = it.messages.filterNot { message -> message.failed },
                input = text.takeIf { value -> value != tr("chat.imageSent") } ?: "",
                errorBanner = null,
                lastFailedText = null,
            )
        }
        send()
    }

    fun clearError() = _state.update { it.copy(errorBanner = null, lastFailedText = null) }

    fun attachImage(uri: Uri, onPrepared: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val prepared = withContext(Dispatchers.IO) {
                ImageTools.prepareChatImage(getApplication(), uri)
            }
            if (prepared == null) {
                _state.update { it.copy(toast = tr("toast.openImage")) }
                onPrepared(false)
            } else {
                _state.update { it.copy(attachment = Attachment(prepared.dataUrl, prepared.preview)) }
                android.util.Log.i("VivianChat", "Image prepared for chat: ${prepared.bytes} bytes")
                onPrepared(true)
            }
        }
    }

    fun clearAttachment() = _state.update { it.copy(attachment = null) }

    // ----------------------------------------------------------------- voice

    fun startRecording(): Boolean {
        val current = _state.value
        if (current.recording || current.transcribing || current.sending) return false
        stopSpeaking()
        if (!recorder.start()) {
            _state.update { it.copy(toast = tr("toast.micDenied")) }
            return false
        }
        _state.update { it.copy(recording = true, recordSeconds = 0, errorBanner = null) }
        recordTicker = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                val seconds = _state.value.recordSeconds + 1
                _state.update { it.copy(recordSeconds = seconds) }
                if (seconds >= MAX_RECORD_SECONDS) {
                    stopRecording()
                    break
                }
            }
        }
        return true
    }

    fun stopRecording(
        autoSend: Boolean = true,
        sendDispatcher: ((() -> Unit) -> Unit)? = null,
    ) {
        if (!_state.value.recording) return
        recordTicker?.cancel()
        _state.update { it.copy(recording = false, recordSeconds = 0, audioLevel = 0f, transcribing = true) }
        viewModelScope.launch {
            val file = recorder.stop()
            if (file == null) {
                _state.update { it.copy(transcribing = false, toast = tr("toast.silence")) }
                return@launch
            }
            try {
                val text = withContext(Dispatchers.IO) {
                    api.speechToText(file, _state.value.language)
                }
                if (text.isBlank()) {
                    _state.update { it.copy(toast = tr("toast.unclear")) }
                } else {
                    _state.update { state ->
                        state.copy(input = if (state.input.isBlank()) text else "${state.input} $text")
                    }
                    if (autoSend) {
                        val sendAction = { send() }
                        if (sendDispatcher != null) sendDispatcher(sendAction) else sendAction()
                    }
                }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            } finally {
                file.delete()
                _state.update { it.copy(transcribing = false) }
            }
        }
    }

    fun stopRecording() = stopRecording(autoSend = true)

    fun cancelRecording() {
        recordTicker?.cancel()
        recorder.cancel()
        _state.update { it.copy(recording = false, recordSeconds = 0, audioLevel = 0f) }
    }

    private fun speak(text: String) {
        val current = _state.value
        if (current.muted || text.isBlank()) {
            android.util.Log.d("VivianTTS", "speak skipped: muted=${current.muted}, blank=${text.isBlank()}")
            return
        }
        val speech = SpeechText.trimForSpeech(text)
        if (speech.isBlank()) {
            android.util.Log.d("VivianTTS", "speak skipped: speech is blank after trimming")
            return
        }
        viewModelScope.launch {
            try {
                android.util.Log.d("VivianTTS", "Requesting TTS for: $speech (voiceId=${settings.voiceId})")
                val bytes = withContext(Dispatchers.IO) {
                    api.textToSpeech(speech, current.language, settings.voiceId.takeIf { it.isNotBlank() })
                }
                android.util.Log.d("VivianTTS", "TTS received ${bytes.size} bytes, playing...")
                tts.play(bytes, cacheKey = "${current.language}:${settings.voiceId}:$speech")
            } catch (error: Exception) {
                android.util.Log.e("VivianTTS", "TTS request or playback failed", error)
            }
        }
    }

    fun stopSpeaking() = tts.stop()

    // ---------------------------------------------------------- conversations

    fun newConversation() {
        if (_state.value.sending) return
        startNewConversationInternal()
        _state.update { it.copy(screen = Screen.CHAT) }
    }

    private fun startNewConversationInternal() {
        _state.update {
            it.copy(
                conversationId = UUID.randomUUID().toString(),
                conversationTitle = "",
                messages = emptyList(),
                input = "",
                attachment = null,
                sending = false,
                errorBanner = null,
                lastFailedText = null,
            )
        }
        persist()
    }

    fun openConversation(id: String) {
        if (id.isBlank()) return
        val summary = _state.value.conversations.find { it.id == id }
        _state.update {
            it.copy(
                screen = Screen.CHAT,
                conversationId = id,
                conversationTitle = summary?.title ?: it.conversationTitle,
                loadingMessages = true,
                errorBanner = null,
            )
        }
        viewModelScope.launch {
            try {
                val messages = withContext(Dispatchers.IO) { api.readConversation(id) }
                _state.update {
                    it.copy(
                        messages = messages.ifEmpty { emptyList() },
                        loadingMessages = false,
                        cloudIds = it.cloudIds + id,
                    )
                }
                persist()
            } catch (error: Exception) {
                if (signOutIfAuth(error)) return@launch
                _state.update {
                    it.copy(loadingMessages = false, errorBanner = readable(error))
                }
            }
        }
    }

    fun refreshConversations() {
        viewModelScope.launch { refreshConversationsInternal() }
    }

    /** Appends the next page of cloud conversations (no-op when exhausted). */
    fun loadMoreConversations() {
        if (conversationOffset == null) return
        viewModelScope.launch { refreshConversationsInternal(loadMore = true) }
    }

    private suspend fun refreshConversationsInternal(loadMore: Boolean = false) {
        if (_state.value.token == null) return
        val offset = if (loadMore) conversationOffset ?: return else 0
        if (!loadMore) _state.update { it.copy(loadingConversations = true) }
        try {
            val page = withContext(Dispatchers.IO) { api.listConversations(offset) }
            conversationOffset = page.nextOffset
            _state.update { state ->
                val known = state.conversations.map { conversation -> conversation.id }.toSet()
                val merged = if (loadMore) {
                    state.conversations + page.items.filterNot { it.id in known }
                } else {
                    // The fresh page wins for the entries it contains. Everything
                    // else is kept: chats started offline or mid-send only exist
                    // locally, and older cloud pages must not disappear just
                    // because the list was refreshed.
                    val serverIds = page.items.map { conversation -> conversation.id }.toSet()
                    page.items + state.conversations.filterNot { it.id in serverIds }
                }
                state.copy(
                    conversations = merged.sortedByDescending { it.updatedAt },
                    cloudIds = state.cloudIds + page.items.map { it.id },
                    loadingConversations = false,
                )
            }
        } catch (error: Exception) {
            _state.update { it.copy(loadingConversations = false) }
            signOutIfAuth(error)
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { api.deleteConversation(id) }
                val wasActive = _state.value.conversationId == id
                _state.update {
                    it.copy(
                        conversations = it.conversations.filterNot { conversation -> conversation.id == id },
                        cloudIds = it.cloudIds - id,
                        toast = tr("toast.deletedConv"),
                    )
                }
                if (wasActive) startNewConversationInternal()
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun previewConversation(id: String) {
        if (id.isBlank()) return
        val summary = _state.value.conversations.find { it.id == id }
        _state.update {
            it.copy(
                previewConversationId = id,
                previewConversationTitle = summary?.title ?: tr("conv.untitled"),
                previewMessages = emptyList(),
                loadingPreview = true,
            )
        }
        viewModelScope.launch {
            try {
                val messages = withContext(Dispatchers.IO) { api.readConversation(id) }
                _state.update {
                    if (it.previewConversationId == id) {
                        it.copy(previewMessages = messages, loadingPreview = false)
                    } else it
                }
            } catch (error: Exception) {
                if (signOutIfAuth(error)) return@launch
                _state.update {
                    it.copy(loadingPreview = false, toast = readable(error))
                }
            }
        }
    }

    fun dismissPreview() {
        _state.update {
            it.copy(
                previewConversationId = null,
                previewConversationTitle = "",
                previewMessages = emptyList(),
                loadingPreview = false,
            )
        }
    }

    fun openConversationFromPreview() {
        val id = _state.value.previewConversationId ?: return
        dismissPreview()
        openConversation(id)
    }

    fun deleteConversationFromPreview() {
        val id = _state.value.previewConversationId ?: return
        dismissPreview()
        deleteConversation(id)
    }

    // ---------------------------------------------------------------- memory

    fun refreshMemories() {
        viewModelScope.launch { refreshMemoriesInternal() }
    }

    private suspend fun refreshMemoriesInternal() {
        if (_state.value.token == null || _state.value.loadingMemories) return
        _state.update { it.copy(loadingMemories = true) }
        try {
            val (memories, companion) = withContext(Dispatchers.IO) { api.getMemory() }
            val summary = runCatching { withContext(Dispatchers.IO) { api.getMemorySummary() } }.getOrNull()
            _state.update {
                it.copy(
                    memories = memories,
                    companion = companion ?: it.companion,
                    memorySummary = summary ?: it.memorySummary,
                    loadingMemories = false,
                    memoriesLoaded = true,
                )
            }
        } catch (error: Exception) {
            _state.update { it.copy(loadingMemories = false) }
            if (error is ApiException && error.status == 401) forceSignOut(error.message)
        }
    }

    fun loadMemorySummary() {
        if (_state.value.token == null) return
        _state.update { it.copy(loadingMemorySummary = true) }
        viewModelScope.launch {
            try {
                val summary = withContext(Dispatchers.IO) { api.getMemorySummary() }
                _state.update { it.copy(memorySummary = summary, loadingMemorySummary = false) }
            } catch (error: Exception) {
                _state.update { it.copy(loadingMemorySummary = false) }
                signOutIfAuth(error)
            }
        }
    }

    fun generateMemorySummary() {
        if (_state.value.token == null || _state.value.generatingSummary) return
        _state.update { it.copy(generatingSummary = true) }
        viewModelScope.launch {
            try {
                val summary = withContext(Dispatchers.IO) { api.generateMemorySummary() }
                _state.update {
                    it.copy(
                        memorySummary = summary,
                        generatingSummary = false,
                        toast = tr("toast.summaryDone"),
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(generatingSummary = false) }
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun saveMemorySummary(text: String) {
        if (_state.value.token == null || _state.value.savingSummary) return
        _state.update { it.copy(savingSummary = true) }
        viewModelScope.launch {
            try {
                val saved = withContext(Dispatchers.IO) { api.saveMemorySummary(text) }
                _state.update {
                    it.copy(
                        memorySummary = saved,
                        savingSummary = false,
                        toast = tr("toast.summarySaved"),
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(savingSummary = false) }
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun saveMemory(id: Int?, text: String, category: String, importance: Int) {
        val clean = text.trim()
        if (clean.isBlank()) {
            _state.update { it.copy(toast = tr("toast.writeMemory")) }
            return
        }
        viewModelScope.launch {
            try {
                val saved = withContext(Dispatchers.IO) {
                    api.saveMemory(id, clean.take(500), category, importance)
                }
                if (saved != null) {
                    _state.update { state ->
                        val next = (listOf(saved) + state.memories.filterNot { it.id == saved.id })
                            .sortedWith(compareByDescending<MemoryItem> { it.importance })
                        state.copy(memories = next, toast = tr("toast.memorySaved"))
                    }
                }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun deleteMemory(id: Int) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { api.deleteMemory(id) }
                _state.update {
                    it.copy(
                        memories = it.memories.filterNot { memory -> memory.id == id },
                        toast = tr("toast.memoryDeleted"),
                    )
                }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    // ---------------------------------------------------------------- scenes

    fun refreshScenes() {
        viewModelScope.launch { refreshScenesInternal() }
    }

    private suspend fun refreshScenesInternal() {
        if (_state.value.token == null || _state.value.loadingScenes) return
        _state.update { it.copy(loadingScenes = true) }
        try {
            val (scenes, active) = withContext(Dispatchers.IO) { api.getScenes() }
            _state.update {
                it.copy(
                    scenes = scenes,
                    activeSceneId = active,
                    loadingScenes = false,
                )
            }
            settings.activeSceneId = active
            loadBackgroundFor(active)
        } catch (error: Exception) {
            _state.update { it.copy(loadingScenes = false) }
            if (error is ApiException && error.status == 401) forceSignOut(error.message)
        }
    }

    fun selectScene(id: String?) {
        if (_state.value.activeSceneId == id) return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { api.selectScene(id) }
                _state.update { it.copy(activeSceneId = id) }
                settings.activeSceneId = id
                loadBackgroundFor(id)
                _state.update { it.copy(toast = if (id == null) tr("toast.sceneOff") else tr("toast.sceneChanged")) }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    private fun applySceneFromServer(id: String) {
        _state.update { it.copy(activeSceneId = id) }
        settings.activeSceneId = id
        loadBackgroundFor(id)
    }

    fun addSceneFromUrl(label: String, url: String) {
        val clean = label.trim()
        if (clean.isBlank() || clean.length > 50) {
            _state.update { it.copy(toast = tr("toast.sceneName")) }
            return
        }
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            _state.update { it.copy(toast = tr("toast.sceneUrl")) }
            return
        }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { api.addSceneFromUrl(clean, url) }
                refreshScenesInternal()
                _state.update { it.copy(toast = tr("toast.sceneAdded")) }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun uploadScene(label: String, uri: Uri) {
        val clean = label.trim()
        if (clean.isBlank() || clean.length > 50) {
            _state.update { it.copy(toast = tr("toast.sceneName")) }
            return
        }
        viewModelScope.launch {
            val upload = withContext(Dispatchers.IO) {
                ImageTools.readForUpload(getApplication(), uri)
            }
            if (upload == null) {
                _state.update { it.copy(toast = tr("toast.sceneReadFail")) }
                return@launch
            }
            try {
                withContext(Dispatchers.IO) {
                    api.uploadScene(clean, upload.first, upload.second, upload.third)
                }
                refreshScenesInternal()
                _state.update { it.copy(toast = tr("toast.sceneAdded")) }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun deleteScene(id: String) {
        viewModelScope.launch {
            try {
                if (_state.value.activeSceneId == id) {
                    withContext(Dispatchers.IO) { api.selectScene(null) }
                    _state.update { it.copy(activeSceneId = null) }
                    settings.activeSceneId = null
                    _background.value = null
                }
                withContext(Dispatchers.IO) { api.deleteScene(id) }
                _state.update {
                    it.copy(scenes = it.scenes.filterNot { scene -> scene.id == id }, toast = tr("toast.sceneDeleted"))
                }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    // ---------------------------------------------------------- live2d models

    /** "Reload model" — refresh panel data on the next chat frame. */
    fun reloadModel() {
        refreshModels()
        _state.update { it.copy(toast = tr("toast.modelReloaded")) }
    }

    /** "Reset position & zoom" — asks the stage to re-fit. */
    fun resetModelPosition() {
        _state.update {
            it.copy(
                stageResetKey = it.stageResetKey + 1,
                toast = tr("toast.posReset"),
            )
        }
    }

    fun refreshModels() {
        if (_state.value.loadingModels || _state.value.token == null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingModels = true) }
            try {
                val (packs, usage) = withContext(Dispatchers.IO) { api.getModels() }
                // Older builds indexed packs without expressions/motions;
                // rebuild those entries from the extracted manifest.
                val repaired = withContext(Dispatchers.IO) {
                    val synced = live2d.syncedPacks()
                    synced.forEach { (packId, pack) ->
                        if (pack.expressions.isEmpty() && pack.motionGroups.isEmpty()) {
                            live2d.reindex(packId)
                        }
                    }
                    live2d.syncedPacks()
                }
                _state.update {
                    it.copy(
                        models = packs,
                        loadingModels = false,
                        modelUsage = usage,
                        syncedModelPacks = repaired,
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(loadingModels = false) }
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun setTextureQuality(value: String) {
        settings.textureQuality = value
        _state.update { it.copy(textureQuality = value) }
    }

    fun toggleExpression(name: String) {
        val current = _state.value.activeExpressions
        val next = if (name in current) current - name else current + name
        settings.activeExpressions = next
        _state.update { it.copy(activeExpressions = next) }
    }

    /** SAF-picked `.zip` import — mirrors the web upload flow end to end. */
    fun uploadModelZip(uri: Uri) {
        if (_state.value.uploadingModel || _state.value.syncingModelId != null) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            _state.update { it.copy(uploadingModel = true, modelUploadProgress = 0) }
            val zip = File(app.cacheDir, "import-${System.currentTimeMillis()}.zip")
            try {
                withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        zip.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw ApiException(0, tr("toast.openZip"))
                    if (zip.length() < 1 || zip.length() > 0x20000000L) {
                        throw ApiException(502, tr("toast.zipTooBig"))
                    }
                }
                val manifests = withContext(Dispatchers.IO) { live2d.collectManifests(zip) }
                val packName = manifests.firstOrNull()?.name ?: "model"
                val packId = withContext(Dispatchers.IO) {
                    val draft = api.createModelUpload(zip.length(), manifests)
                    api.uploadModelPackage(
                        zip,
                        draft.id,
                    ) { percent -> _state.update { it.copy(modelUploadProgress = percent) } }
                    api.finalizeModelUpload(draft.id)
                    draft.id
                }
                val manifestPath = manifests.first().path
                downloadPack(packId, packName, manifestPath)
                reinstallModelPreference("$packId:$manifestPath")
                _state.update {
                    it.copy(
                        syncedModelPacks = live2d.syncedPacks(),
                        toast = trf("toast.uploadSynced", packName),
                    )
                }
                refreshModels()
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            } finally {
                zip.delete()
                _state.update { it.copy(uploadingModel = false, modelUploadProgress = 0) }
            }
        }
    }

    fun syncModel(packId: String) {
        if (_state.value.syncingModelId != null) return
        val pack = _state.value.models.find { it.id == packId } ?: return
        val modelId = _state.value.activeModelId
            ?.takeIf { it.startsWith("$packId:") }
            ?: pack.manifests.firstOrNull()?.let { "$packId:${it.path}" }
            ?: return
        val manifestPath = modelId.removePrefix("$packId:")
        viewModelScope.launch {
            try {
                downloadPack(packId, pack.name, manifestPath)
                reinstallModelPreference(modelId)
                _state.update {
                    it.copy(
                        syncedModelPacks = live2d.syncedPacks(),
                        toast = trf("toast.modelSynced", pack.name),
                    )
                }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            } finally {
                _state.update { it.copy(syncingModelId = null, modelSyncProgress = 0) }
            }
        }
    }

    fun selectModel(modelId: String) {
        if (_state.value.activeModelId == modelId) return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { api.setModelPreference(modelId) }
                settings.activeModelId = modelId
                _state.update { it.copy(activeModelId = modelId, toast = tr("toast.modelSelected")) }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    /**
     * Unload the active model — clears the local preference (the server write
     * is best-effort) so the stage falls back to the orb. Useful when a pack
     * loads badly and the user wants to swap models.
     */
    fun unloadModel() {
        if (_state.value.activeModelId == null) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { runCatching { api.setModelPreference("") } }
            settings.activeModelId = null
            _state.update { it.copy(activeModelId = null, toast = tr("toast.modelUnloaded")) }
        }
    }

    /**
     * Remove the local copy of a pack from this device only — the cloud pack
     * stays untouched so it can be downloaded again.
     */
    fun deleteModelFromDevice(packId: String) {
        if (_state.value.syncedModelPacks[packId] == null) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { live2d.delete(packId) }
            val activeRemoved = _state.value.activeModelId?.startsWith("$packId:") == true
            if (activeRemoved) {
                withContext(Dispatchers.IO) { runCatching { api.setModelPreference("") } }
                settings.activeModelId = null
            }
            _state.update {
                it.copy(
                    syncedModelPacks = it.syncedModelPacks - packId,
                    activeModelId = if (activeRemoved) null else it.activeModelId,
                    toast = tr("toast.modelDeviceDeleted"),
                )
            }
        }
    }

    /**
     * Remove the pack from the cloud account only — files already on this
     * device stay, so the stage can keep running from the local copy.
     */
    fun deleteModelFromCloud(packId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { api.deleteModel(packId) }
            } catch (error: Exception) {
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
                return@launch
            }
            _state.update {
                it.copy(
                    models = it.models.filterNot { pack -> pack.id == packId },
                    toast = tr("toast.modelCloudDeleted"),
                )
            }
        }
    }

    /** Re-send the preference only when the server-side state disagrees. */
    private suspend fun reinstallModelPreference(modelId: String) {
        if (_state.value.activeModelId != modelId) {
            try {
                withContext(Dispatchers.IO) { api.setModelPreference(modelId) }
            } catch (_: Exception) {
                // A failed preference write must not fail a finished download.
            }
        }
        settings.activeModelId = modelId
        _state.update { it.copy(activeModelId = modelId) }
    }

    private suspend fun downloadPack(packId: String, name: String, manifestPath: String): LocalModelPack {
        _state.update { it.copy(syncingModelId = packId, modelSyncProgress = 0) }
        val ticket = withContext(Dispatchers.IO) { api.getModelDownload(packId) }
        val zip = File(getApplication<Application>().cacheDir, "model-${packId.hashCode()}.zip")
        try {
            withContext(Dispatchers.IO) {
                api.downloadModelPackage(ticket, zip) { percent ->
                    _state.update { it.copy(modelSyncProgress = percent) }
                }
            }
            return withContext(Dispatchers.IO) { live2d.extract(packId, name, zip) }
        } finally {
            zip.delete()
        }
    }

    /** Boot warm-up: the active model must exist on this device. */
    private suspend fun autoSyncActiveModel() {
        if (_state.value.token == null || _state.value.syncingModelId != null) return
        val modelId = settings.activeModelId ?: return
        val packId = modelId.substringBefore(':')
        val dir = live2d.packDir(packId)
        if (dir.isDirectory && !dir.listFiles().isNullOrEmpty()) return
        try {
            val (packs, usage) = withContext(Dispatchers.IO) { api.getModels() }
            _state.update { it.copy(models = packs, modelUsage = usage) }
        } catch (error: Exception) {
            if (!signOutIfAuth(error)) return
        }
        val pack = _state.value.models.find { it.id == packId } ?: return
        val manifestPath = modelId.removePrefix("$packId:").takeIf { it.isNotBlank() }
            ?: pack.manifests.firstOrNull()?.path
            ?: return
        try {
            downloadPack(packId, pack.name, manifestPath)
            _state.update { it.copy(syncedModelPacks = live2d.syncedPacks()) }
        } catch (_: Exception) {
            // Offline or server hiccup; the UI shows the pack as missing.
        } finally {
            _state.update { it.copy(syncingModelId = null, modelSyncProgress = 0) }
        }
    }

    private fun loadBackgroundFor(id: String?) {
        backgroundJob?.cancel()
        if (id == null) {
            _background.value = null
            return
        }
        backgrounds.get(id)?.let {
            _background.value = it
            return
        }
        val scene = _state.value.scenes.find { it.id == id } ?: return
        backgroundJob = viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { api.loadImage(scene.imageUrl) }
                val bitmap = ImageTools.decodeScene(bytes) ?: return@launch
                backgrounds.put(id, bitmap)
                _background.value = bitmap
            } catch (_: Exception) {
                // Keep the gradient stage when a scene image cannot load.
            }
        }
    }

    fun cachedThumbnail(url: String): ImageBitmap? = thumbnails.get(url)

    suspend fun loadThumbnail(url: String): ImageBitmap? {
        thumbnails.get(url)?.let { return it }
        return try {
            val bytes = withContext(Dispatchers.IO) { api.loadImage(url) }
            ImageTools.decodeScene(bytes, 900)?.also { thumbnails.put(url, it) }
        } catch (_: Exception) {
            null
        }
    }

    // -------------------------------------------------------------- settings

    fun setLanguage(language: String) {
        if (language !in LANGUAGES) return
        settings.language = language
        _state.update { it.copy(language = language) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { runCatching { api.setSpeechLanguage(language) } }
        }
    }

    fun setMuted(muted: Boolean) {
        if (muted) tts.stop()
        settings.muted = muted
        _state.update { it.copy(muted = muted) }
    }

    // ---------------------------------------------------------------- status

    /**
     * Re-probes the three cloud services for the Status panel: the Vercel API
     * (and its bearer session), the Supabase-backed data reads, and vivianAuth
     * on Cloudflare. Any answered HTTP response means "reachable".
     */
    fun checkCloudStatus() {
        if (_state.value.token == null) return
        _state.update {
            it.copy(
                vercelStatus = CloudService("checking"),
                supabaseStatus = CloudService("checking"),
                cloudflareStatus = CloudService("checking"),
            )
        }
        viewModelScope.launch {
            coroutineScope {
                launch {
                    val result = probeService { api.probeApi() }
                    // The Vercel probe runs with the stored bearer token, so a
                    // 2xx response also proves the token session is alive.
                    val marked = if (result.status == "ok") result.copy(detail = tr("status.tokenOk")) else result
                    _state.update { it.copy(vercelStatus = marked) }
                }
                launch {
                    val result = probeService { api.probeSupabase() }
                    _state.update { it.copy(supabaseStatus = result) }
                }
                launch {
                    val result = probeService { api.probeCloudflare() }
                    _state.update { it.copy(cloudflareStatus = result) }
                }
            }
        }
    }

    private suspend fun probeService(probe: () -> Int): CloudService = try {
        val code = withContext(Dispatchers.IO) { probe() }
        when (code) {
            in 200..299 -> CloudService("ok", tr("status.connected"))
            401, 403 -> CloudService("down", formatFor(uiLangFor(_state.value.language), "status.http", code))
            else -> CloudService("ok", formatFor(uiLangFor(_state.value.language), "status.http", code))
        }
    } catch (_: Exception) {
        CloudService("down", tr("status.offline"))
    }

    fun setTheme(mode: ThemeMode) {
        settings.themeMode = mode.name
        _state.update { it.copy(themeMode = mode) }
    }

    fun saveInstructions(text: String) {
        if (text.length > MAX_INSTRUCTIONS) {
            _state.update { it.copy(toast = trf("toast.instructionsTooLong", MAX_INSTRUCTIONS)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(savingInstructions = true) }
            try {
                val clean = text.trim()
                withContext(Dispatchers.IO) { api.setCustomInstructions(clean) }
                settings.cachedInstructions = clean
                _state.update {
                    it.copy(customInstructions = clean, savingInstructions = false, toast = tr("toast.instructionsSaved"))
                }
            } catch (error: Exception) {
                _state.update { it.copy(savingInstructions = false) }
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    fun setBaseUrl(raw: String) {
        val normalized = SettingsStore.normalizeBaseUrl(raw)
        if (normalized == _state.value.baseUrl) {
            _state.update { it.copy(toast = tr("toast.sameAddress")) }
            return
        }
        settings.baseUrl = normalized
        persistJob?.cancel()
        conversationOffset = null
        _state.update {
            it.copy(
                baseUrl = normalized,
                scenes = emptyList(),
                activeSceneId = null,
                memories = emptyList(),
                conversations = emptyList(),
                cloudIds = emptySet(),
                errorBanner = null,
                toast = tr("toast.serverChanged"),
            )
        }
        _background.value = null
        viewModelScope.launch { hydrate() }
    }

    fun resetVivian() {
        if (_state.value.resetting) return
        viewModelScope.launch {
            _state.update { it.copy(resetting = true) }
            try {
                withContext(Dispatchers.IO) { api.resetCompanion() }
                tts.stop()
                persistJob?.cancel()
                settings.clearChat()
                settings.activeSceneId = null
                conversationOffset = null
                _background.value = null
                _state.update {
                    it.copy(
                        resetting = false,
                        memories = emptyList(),
                        companion = CompanionSnapshot(),
                        scenes = emptyList(),
                        activeSceneId = null,
                        conversations = emptyList(),
                        cloudIds = emptySet(),
                        conversationId = "",
                        conversationTitle = "",
                        messages = emptyList(),
                        toast = tr("toast.resetDone"),
                    )
                }
                startNewConversationInternal()
                refreshConversationsInternal()
                refreshScenesInternal()
            } catch (error: Exception) {
                _state.update { it.copy(resetting = false) }
                if (!signOutIfAuth(error)) {
                    _state.update { it.copy(toast = readable(error)) }
                }
            }
        }
    }

    // ------------------------------------------------------------------- ui

    fun navigate(screen: Screen) {
        if (screen != Screen.CHAT) tts.stop()
        _state.update { it.copy(screen = screen) }
        when (screen) {
            Screen.MEMORY -> if (!_state.value.memoriesLoaded) refreshMemories()
            Screen.SCENES -> if (_state.value.scenes.isEmpty()) refreshScenes()
            else -> Unit
        }
    }

    fun consumeToast() = _state.update { it.copy(toast = null) }

    fun dismissAuthError() = _state.update { it.copy(authError = null) }

    private fun persist() {
        val snapshot = _state.value
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(120)
            settings.saveChat(snapshot.conversationId, snapshot.conversationTitle, snapshot.messages)
        }
    }

    private fun upsertConversation(
        conversations: List<ConversationSummary>,
        id: String,
        title: String,
    ): List<ConversationSummary> {
        val entry = ConversationSummary(id, title.ifBlank { tr("conv.untitled") }, System.currentTimeMillis())
        return (listOf(entry) + conversations.filterNot { it.id == id }).take(80)
    }


    /** Interface strings for the current app language (non-composable). */
    private fun tr(key: String): String = stringFor(uiLangFor(_state.value.language), key)

    private fun trf(key: String, vararg args: Any): String =
        formatFor(uiLangFor(_state.value.language), key, *args)

    private fun readable(error: Throwable): String = when (error) {
        is ApiException -> error.message
        else -> tr("toast.genericError")
    }

    /**
     * Central session guard: a 401 from any endpoint means the stored bearer is
     * dead, so every caller must drop to the login screen instead of showing a
     * generic toast and leaving a broken session in place.
     */
    private fun signOutIfAuth(error: Throwable): Boolean {
        if (error is ApiException && error.status == 401) {
            forceSignOut(error.message)
            return true
        }
        return false
    }

    private fun parseTheme(raw: String): ThemeMode = runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.DARK)

    override fun onCleared() {
        tts.release()
        recorder.cancel()
        recordTicker?.cancel()
        super.onCleared()
    }

    private companion object {
        val LANGUAGES = setOf("global", "th", "en", "ja", "ko", "zh")
        const val MAX_RECORD_SECONDS = 90
        const val MAX_INSTRUCTIONS = 2_000
    }
}

