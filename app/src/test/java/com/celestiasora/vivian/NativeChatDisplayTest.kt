package com.celestiasora.vivian

import com.celestiasora.vivian.ui.displayChatReply
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeChatDisplayTest {
    @Test fun hidesTruncatedEmptyCue() {
        assertEquals("", displayChatReply("[slight"))
    }

    @Test fun removesSpokenDisplayCues() {
        assertEquals("Try it", displayChatReply("[playful]\nTry it\n[slightly flustered]"))
    }

    @Test fun keepsNormalSquareBrackets() {
        assertEquals("Use [option]", displayChatReply("Use [option]"))
    }
}