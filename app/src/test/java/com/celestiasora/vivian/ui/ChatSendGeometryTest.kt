package com.celestiasora.vivian.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatSendGeometryTest {
    private val composer = Rect(45f, 560f, 290f, 584f)
    private val bubble = Rect(192f, 470f, 344f, 542f)

    @Test fun alignsToTheComposerAndKeepsTheMeasuredBubbleSize() {
        val geometry = checkNotNull(freezeChatSendGeometry(composer, ChatBubblePlacement(bubble, bubble), Offset(12f, 32f)))

        assertEquals(Rect(180f, 438f, 332f, 510f), geometry.target)
        assertEquals(Offset(-54f, 66f), geometry.launch)
        assertEquals(.83f, geometry.startScale, .0001f)
    }

    @Test fun willNotAnimateIntoAPartiallyClippedLazyRow() {
        val clipped = Rect(192f, 486f, 344f, 542f)
        assertNull(freezeChatSendGeometry(composer, ChatBubblePlacement(bubble, clipped), Offset.Zero))
    }

    @Test fun skipsMissingOrInvalidCoordinates() {
        val measured = ChatBubblePlacement(bubble, bubble)
        assertNull(freezeChatSendGeometry(Rect.Zero, measured, Offset.Zero))
        assertNull(freezeChatSendGeometry(composer, ChatBubblePlacement(bubble, Rect.Zero), Offset.Zero))
        assertNull(freezeChatSendGeometry(composer, measured, Offset(Float.NaN, 0f)))
    }

    @Test fun capsScaleWhenTheComposerIsMuchLargerThanTheTarget() {
        val tallDraft = Rect(45f, 550f, 290f, 650f)
        val geometry = checkNotNull(freezeChatSendGeometry(tallDraft, ChatBubblePlacement(bubble, bubble), Offset.Zero))

        assertEquals(.96f, geometry.startScale, .0001f)
    }
}
