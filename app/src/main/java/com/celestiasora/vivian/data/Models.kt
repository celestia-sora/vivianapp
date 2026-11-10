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

enum class Screen { CHAT, MEMORY, SCENES, SETTINGS }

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
