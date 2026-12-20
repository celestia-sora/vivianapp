package com.celestiasora.vivian.ui

import com.celestiasora.vivian.data.Screen

/** Captured before a chat or dictation request can outlive its originating screen. */
internal class NativeTurnOrigin(
    val screen: Screen,
    private val token: String?,
    private val conversationId: String,
) {
    fun sameConversation(state: AppState): Boolean =
        token != null && state.token == token && state.conversationId == conversationId

    fun canDispatchRecording(state: AppState): Boolean =
        screen in setOf(Screen.CHAT, Screen.COMPANION) && screen == state.screen && sameConversation(state)

    fun canSpeakCompanionReply(state: AppState): Boolean =
        screen == Screen.COMPANION && state.screen == Screen.COMPANION &&
            sameConversation(state) && !state.muted && !state.recording

    /** Guard the paid request itself, not just the player. Chat can never reach [fetch]. */
    fun <T : Any> requestCompanionSpeech(state: AppState, fetch: () -> T): T? =
        if (canSpeakCompanionReply(state)) fetch() else null
}
