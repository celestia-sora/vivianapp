package com.celestiasora.vivian.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryDrawerDragTest {
    @Test fun letsTheDrawerSpringBackWhenTheDragIsShort() {
        assertFalse(shouldCloseHistoryDrawer(99f, 320f, 0f, 24f, 680f))
        assertFalse(shouldCloseHistoryDrawer(23f, 320f, 1_200f, 24f, 680f))
    }

    @Test fun closesOnDistanceOrADeliberateFling() {
        assertTrue(shouldCloseHistoryDrawer(110f, 320f, 0f, 24f, 680f))
        assertTrue(shouldCloseHistoryDrawer(27f, 320f, 900f, 24f, 680f))
    }

    @Test fun recognizesAQuickReversalAsACancel() {
        assertFalse(shouldCloseHistoryDrawer(150f, 320f, -900f, 24f, 680f))
    }
}
