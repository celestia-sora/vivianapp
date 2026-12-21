package com.celestiasora.vivian.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.*
import org.junit.Test

class MenuBackdropTest {
    @Test fun blurIsOptInOnCapableHardwareAndRespectsAccessibilityAndPower() {
        assertTrue(allowVivianGlass(31, true, false, false, false, true))
        assertFalse(allowVivianGlass(30, true, false, false, false, true))
        assertFalse(allowVivianGlass(35, false, false, false, false, true))
        assertFalse(allowVivianGlass(35, true, true, false, false, true))
        assertFalse(allowVivianGlass(35, true, false, true, false, true))
        assertFalse(allowVivianGlass(35, true, false, false, true, true))
        assertFalse(allowVivianGlass(35, true, false, false, false, false))
    }

    @Test fun tileIncludesSourceAndDestinationButNotTheWholeScreen() {
        val host = IntSize(384, 832)
        val result = menuLensTile(Rect(20f, 720f, 65f, 765f), Rect(10f, 501f, 282f, 713f), host, 26)
        assertEquals(IntRect(0, 475, 308, 791), result)
        assertTrue(result.width * result.height < host.width * host.height / 2)
    }

    @Test fun tileClampsAtViewportEdges() {
        val result = menuLensTile(Rect(323.2f, 9.5f, 374.1f, 54f),
            Rect(166f, 56f, 384f, 374.8f), IntSize(384, 376), 26)
        assertEquals(IntRect(140, 0, 384, 376), result)
    }
}
