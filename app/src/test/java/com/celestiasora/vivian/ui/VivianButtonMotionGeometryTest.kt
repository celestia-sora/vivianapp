package com.celestiasora.vivian.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class VivianButtonMotionGeometryTest {
    private val viewport = IntSize(384, 470)
    private val panel = IntSize(272, 214)

    @Test fun composerMenuOpensAboveTheSourceAndFitsBesideLeftEdge() {
        val source = Rect(18f, 402f, 66f, 450f)
        assertEquals(Rect(10f, 181f, 282f, 395f), placeVivianMenu(source, panel, viewport, 10f, 7f))
    }

    @Test fun holdNearTheTopOpensBelowAndClampsTheRightEdge() {
        val source = Rect(344f, 35f, 366f, 57f)
        assertEquals(Rect(102f, 64f, 374f, 278f), placeVivianMenu(source, panel, viewport, 10f, 7f))
    }

    @Test fun exactButtonRectangleIsBothTheFirstAndTheReturningFrame() {
        val source = Rect(18f, 402f, 66f, 450f)
        val target = placeVivianMenu(source, panel, viewport, 10f, 7f)
        assertEquals(source, vivianMenuBounds(source, target, 0f))
        assertEquals(target, vivianMenuBounds(source, target, 1f))
        assertEquals(Rect(14f, 291.5f, 174f, 422.5f), vivianMenuBounds(source, target, .5f))
    }
}
