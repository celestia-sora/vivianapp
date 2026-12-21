package com.celestiasora.vivian.ui

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class MorePanelMotionTest {
    private val card = Rect(130f, 260f, 300f, 340f)
    private val panel = Rect(42f, 12f, 424f, 790f)

    @Test fun expandsFromTheRealCardEvenWithAnInsetPanelHost() {
        val start = morePanelTransform(card, panel, 0f)
        assertEquals(card.width, panel.width * start.scaleX, .01f)
        assertEquals(card.height, panel.height * start.scaleY, .01f)
        assertEquals(card.left, panel.left + start.x, .01f)
        assertEquals(card.top, panel.top + start.y, .01f)
        assertEquals(MorePanelTransform(), morePanelTransform(card, panel, 1f))
    }

    @Test fun reversingReusesTheSameMeasuredTrajectory() {
        val midpoint = morePanelTransform(card, panel, .5f)
        assertEquals((card.width + panel.width) / 2, panel.width * midpoint.scaleX, .01f)
        assertEquals((card.top + panel.top) / 2, panel.top + midpoint.y, .01f)
        // When retraction reaches zero, the translated panel exactly covers the original card.
        val closed = morePanelTransform(card, panel, -.01f)
        assertEquals(card.right, panel.left + closed.x + panel.width * closed.scaleX, .01f)
        assertEquals(card.bottom, panel.top + closed.y + panel.height * closed.scaleY, .01f)
    }

    @Test fun invalidGeometryIsIdentityRatherThanZeroScale() {
        assertEquals(MorePanelTransform(), morePanelTransform(card, Rect.Zero, 0f))
        assertEquals(MorePanelTransform(), morePanelTransform(Rect.Zero, panel, 0f))
        assertEquals(MorePanelTransform(), morePanelTransform(card, panel, Float.NaN))
    }
}