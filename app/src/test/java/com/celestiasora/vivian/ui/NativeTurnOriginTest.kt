package com.celestiasora.vivian.ui

import com.celestiasora.vivian.data.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeTurnOriginTest {
    private val companion = AppState(screen = Screen.COMPANION, token = "session", conversationId = "chat")
    private val chat = companion.copy(screen = Screen.CHAT)

    @Test fun chatNeverMakesAPaidRequestEvenIfTheReplyArrivesInCompanion() {
        val textOnly = NativeTurnOrigin(Screen.CHAT, "session", "chat")
        assertNull(textOnly.requestCompanionSpeech(chat) { error("Chat must not request speech") })
        assertNull(textOnly.requestCompanionSpeech(companion) { error("Switching tabs must not upgrade a Chat turn") })
    }

    @Test fun companionSpeechIsStillAvailableForTheActiveConversation() {
        val turn = NativeTurnOrigin(Screen.COMPANION, "session", "chat")
        var requests = 0
        assertEquals("audio", turn.requestCompanionSpeech(companion) { requests++; "audio" })
        assertEquals(1, requests)
    }

    @Test fun staleOrMutedCompanionRepliesDontReachThePaidRequest() {
        val turn = NativeTurnOrigin(Screen.COMPANION, "session", "chat")
        listOf(chat, companion.copy(muted = true), companion.copy(recording = true),
            companion.copy(conversationId = "other"), companion.copy(token = null),
            companion.copy(token = "different session")).forEach { state ->
            assertNull(turn.requestCompanionSpeech(state) { error("Stale or muted speech must not be requested") })
        }
    }

    @Test fun transcriptionRetainsItsSurfaceAndDoesNotAutoSendAcrossTabs() {
        val chatMic = NativeTurnOrigin(Screen.CHAT, "session", "chat")
        val companionMic = NativeTurnOrigin(Screen.COMPANION, "session", "chat")
        assertTrue(chatMic.canDispatchRecording(chat))
        assertTrue(companionMic.canDispatchRecording(companion))
        assertFalse(chatMic.canDispatchRecording(companion))
        assertFalse(companionMic.canDispatchRecording(chat))
        assertFalse(companionMic.canDispatchRecording(companion.copy(conversationId = "another")))
    }
}
