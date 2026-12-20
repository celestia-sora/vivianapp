package com.celestiasora.vivian.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DockDragTest {
    @Test fun followsFingerAndSettlesOnlyPastHalfTab() {
        assertEquals(0.45f, DockDrag.move(0f, 36f, 80f), .001f)
        assertEquals(0, DockDrag.settle(DockDrag.move(0f, 36f, 80f), 0))
        assertEquals(1, DockDrag.settle(DockDrag.move(0f, 46f, 80f), 0))
    }

    @Test fun supportsDraggingEitherWayAndClampsAtEnds() {
        assertEquals(0f, DockDrag.move(1f, -220f, 80f), .001f)
        assertEquals(2f, DockDrag.move(1f, 220f, 80f), .001f)
        assertEquals(1, DockDrag.settle(DockDrag.move(2f, -50f, 80f), 2))
    }

    @Test fun ignoresInvalidInputsWithoutNavigatingOutsideTabs() {
        assertEquals(1f, DockDrag.move(1f, 50f, 0f), .001f)
        assertEquals(2, DockDrag.settle(Float.NaN, 3))
    }
}
