package com.celestiasora.vivian.ui

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.*
import org.junit.Test

class VivianSpringMotionTest {
    // Sample the same primitive Compose runs, project it through the real drawing geometry,
    // and require a visible displacement across multiple displayed frames at 60 Hz.
    private fun trajectory(s: SpringSpec<Float>, from: Float, to: Float, v: Float = 0f): List<Float> {
        val spec = FloatSpringSpec(s.dampingRatio, s.stiffness, s.visibilityThreshold ?: .001f)
        return (0..60).map { spec.getValueFromNanos(it * 16_666_667L, from, to, v) }
    }

    @Test fun shortTapHasVisibleCrestThenVisibleReboundEvenForSmallestControlBudget() {
        val peak = physicalPressPeak(1.025f)
        val frames = trajectory(controlReleaseSpring, 1f, 1f, tapReleaseVelocity(1f, peak, 0f))
            .map { controlScale(it, peak) }
        assertTrue(frames.take(9).count { it >= 1.05f } >= 2)
        assertTrue(frames.drop(7).take(12).count { it <= .985f } >= 2)
        assertEquals(1f, frames.last(), .001f)
    }

    @Test fun heldButtonReboundsThroughRestWithoutAddingAnotherTapKick() {
        val peak = physicalPressPeak(1.09f)
        val v = tapReleaseVelocity(peak, peak, 0f)
        assertEquals(0f, v, 0f)
        val frame = trajectory(controlReleaseSpring, peak, 1f, v).map { controlScale(it, peak) }
        assertTrue(frame.count { it < .975f } >= 2)
        assertTrue(frame.drop(11).count { it > 1.006f } >= 2)
        assertTrue(frame.all { it in .925f..1.15f })
    }

    private val card = Rect(16f, 232f, 184f, 320f)
    private val viewport = Rect(0f, 0f, 384f, 830f)

    @Test fun moreEntryExpandsPastFullSizeThenRevealsAReturnForMultipleFrames() {
        val draw = trajectory(surfaceEnterSpring, 0f, 1f).map { morePanelTransform(card, viewport, it) }
        assertTrue(draw.take(16).count { it.scaleX > 1.04f && it.scaleY > 1.04f } >= 2)
        assertTrue(draw.drop(15).take(12).count { it.scaleY < .98f } >= 2)
        assertEquals(1f, draw.last().scaleY, .001f)
    }

    @Test fun moreReturnCompressesTheSourceThenSpringsOutToTheSameTile() {
        val draw = trajectory(surfaceReturnSpring, 1f, 0f).map { morePanelTransform(card, viewport, it) }
        assertTrue(draw.count { it.scaleX * viewport.width < card.width * .91f } >= 2)
        assertTrue(draw.drop(11).count { it.scaleY * viewport.height > card.height * 1.06f } >= 2)
        assertEquals(card.height, viewport.height * draw.last().scaleY, .1f)
    }

    @Test fun popoverOutlineAndContentShareOvershootThatRemainsOnscreen() {
        val host = IntSize(384, 600)
        val at = Rect(325f, 31f, 373f, 79f)
        val target = placeVivianMenu(at, IntSize(280, 300), host, 10f, 7f)
        val draw = trajectory(surfaceEnterSpring, 0f, 1f).map {
            fittedMenuFrame(vivianMenuBounds(at, target, it), host)
        }
        assertTrue(draw.count { it.width > target.width * 1.04f } >= 2)
        assertTrue(draw.all { it.left >= -.001f && it.right <= host.width + .001f &&
            it.top >= -.001f && it.bottom <= host.height + .001f })
    }

    @Test fun intermediateTapCannotProduceUnboundedVisualScales() {
        val p = physicalPressPeak(1.025f)
        assertTrue(controlScale(2f, p) in 1.07f..1.08f)
        assertTrue(controlScale(-.5f, p) in .95f..0.97f)
    }
}
