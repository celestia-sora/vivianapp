package com.celestiasora.vivian.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatDrawerSwipeTest {
    @Test fun respectsBothSystemGestureZones() {
        assertFalse(chatDrawerSwipeCanStart(20f, 384, 34, 30))
        assertTrue(chatDrawerSwipeCanStart(48f, 384, 34, 30))
        assertFalse(chatDrawerSwipeCanStart(360f, 384, 34, 30))
        assertFalse(chatDrawerSwipeCanStart(16f, 40, 24, 24))
    }

    @Test fun waitsForSlopBeforeTakingADominantRightwardMove() {
        assertEquals(DrawerSwipeAxis.WAIT, chatDrawerSwipeAxis(7f, 2f, 8f))
        assertEquals(DrawerSwipeAxis.RIGHT, chatDrawerSwipeAxis(15f, -4f, 8f))
        assertEquals(DrawerSwipeAxis.OTHER, chatDrawerSwipeAxis(-15f, 4f, 8f))
        assertEquals(DrawerSwipeAxis.OTHER, chatDrawerSwipeAxis(5f, 24f, 8f))
        assertEquals(DrawerSwipeAxis.OTHER, chatDrawerSwipeAxis(16f, 15f, 8f))
    }

    @Test fun opensOnlyAfterACompletedRightSwipe() {
        assertTrue(chatDrawerSwipeShouldOpen(95f, -18f, 72f))
        assertFalse(chatDrawerSwipeShouldOpen(45f, 5f, 72f))
        assertFalse(chatDrawerSwipeShouldOpen(95f, 83f, 72f))
        assertFalse(chatDrawerSwipeShouldOpen(-95f, 0f, 72f))
    }
}
