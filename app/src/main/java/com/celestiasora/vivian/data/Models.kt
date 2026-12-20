package com.celestiasora.vivian.data

import androidx.compose.ui.graphics.ImageBitmap

data class ChatMessage(
    val id: String,
    val role: String,
    val text: String,
    val timestamp: String,
    val pending: Boolean = false,
    val failed: Boolean = false,
    val hasImage: Boolean = false,
)

data class ConversationSummary(
    val id: String,
    val title: String,
    val updatedAt: Long,
)

data class ConversationPage(
    val items: List<ConversationSummary>,
    val nextOffset: Int?,
)

data class MemoryItem(
    val id: Int,
    val memory: String,
    val category: String,
    val importance: Int,
    val updatedAt: String? = null,
)

data class CompanionSnapshot(
    val affinity: Int = 22,
    val trust: Int = 18,
    val familiarity: Int = 8,
    val mood: String = "calm",
    val moodIntensity: Int = 35,
)

data class SceneItem(
    val id: String,
    val label: String,
    val imageUrl: String,
    val thumbnailUrl: String,
    val updatedAt: String? = null,
)

data class CloudModelManifest(
    val path: String,
    val name: String,
)

// model key format is "$id:$manifestPath"
data class CloudModelPack(
    val id: String,
    val name: String,
    val byteSize: Long = 0,
    val scope: String? = null,
    val updatedAt: String? = null,
    val manifests: List<CloudModelManifest> = emptyList(),
)

data class ModelDownloadTicket(
    val url: String,
    val byteSize: Long,
)

data class ModelUploadDraft(
    val id: String,
    val byteSize: Long,
)

data class LocalModelPack(
    val packId: String,
    val manifestPath: String,
    val name: String,
    val expressions: List<String> = emptyList(),
    val motionGroups: List<String> = emptyList(),
    val media: List<String> = emptyList(),
)

data class VoicePreferences(
    val voiceId: String = "",
    val speechLanguage: String = "th",
    val speakingSpeed: Float? = null,
)

data class ChatResult(
    val text: String,
    val sceneId: String?,
    val memories: List<MemoryItem>,
    val companion: CompanionSnapshot?,
)

data class Attachment(
    val dataUrl: String,
    val preview: ImageBitmap,
)

data class ChatCache(
    val conversationId: String,
    val title: String,
    val messages: List<ChatMessage>,
)

enum class Screen { CHAT, COMPANION, MENU, PLUGINS, CONVERSATIONS, MEMORY, CHARACTER, SCENES, VOICE, STATUS, SETTINGS }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AuthUser(
    val id: String,
    val email: String?,
)

class ApiException(
    val status: Int,
    override val message: String,
    val code: String? = null,
) : Exception(message)
