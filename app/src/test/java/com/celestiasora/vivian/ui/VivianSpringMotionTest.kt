package com.celestiasora.vivian.ui

import androidx.compose.animation.core.FloatSpringSpec
import org.junit.Assert.*
import org.junit.Test

class VivianSpringMotionTest {
    @Test fun subFrameTapGrowsThenSettlesWithoutHoldingTheClick() {
        val peak = 1.09f
        val v = tapReleaseVelocity(1f, peak, 0f)
        val spec = FloatSpringSpec(controlReleaseSpring.dampingRatio, controlReleaseSpring.stiffness, .0006f)
        val frame = (0..30).map { controlScale(spec.getValueFromNanos(it * 16_000_000L, 1f, 1f, v), peak) }
        assertTrue(frame.max() > 1.04f)
        assertTrue(frame.min() < 1f)
        assertEquals(1f, frame.last(), .001f)
        assertTrue(frame.all { it in .987f..peak })
    }

    @Test fun longPressDoesNotReceiveASecondKickAndFramesCannotEscapeTheScaleBudget() {
        assertEquals(-.6f, tapReleaseVelocity(1.08f, 1.09f, -.6f), .00001f)
        assertEquals(1.025f, controlScale(1.5f, 1.025f), .00001f)
        assertEquals(.9965f, controlScale(.5f, 1.025f), .00001f)
    }
}
