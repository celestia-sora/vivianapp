package com.celestiasora.vivian.data

import androidx.compose.ui.graphics.ImageBitmap

/** Chat turn rendered in the app. [role] is "user" or "assistant". */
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

/** One page of `/api/conversations`; [nextOffset] is null on the last page. */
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

/** One `*.model3.json` inside a cloud model package. */
data class CloudModelManifest(
    val path: String,
    val name: String,
)

/**
 * A model package on the cloud storage (R2 blob behind a presigned URL).
 * [id] is the raw pack id; a concrete model key combines pack and manifest
 * as `"{id}:{manifestPath}"`, exactly like the web client does.
 */
data class CloudModelPack(
    val id: String,
    val name: String,
    val byteSize: Long = 0,
    val scope: String? = null,
    val updatedAt: String? = null,
    val manifests: List<CloudModelManifest> = emptyList(),
)

/** Presigned download ticket from `GET /api/models/{id}`. */
data class ModelDownloadTicket(
    val url: String,
    val byteSize: Long,
)

/** Draft id from `POST /api/models` before the parts are uploaded. */
data class ModelUploadDraft(
    val id: String,
    val byteSize: Long,
)

/** A package extracted under `filesDir/live2d/packages/`. */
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

enum class Screen { CHAT, MENU, CONVERSATIONS, MEMORY, CHARACTER, SCENES, VOICE, STATUS, SETTINGS }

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
