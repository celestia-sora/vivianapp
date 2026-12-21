package com.celestiasora.vivian.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring

/** Scale is visual only. Cap even interrupted flicks; the measured hit target never changes. */
internal fun controlScale(value: Float, peak: Float): Float =
    value.coerceIn(1f - (peak - 1f) * .14f, peak)

internal fun tapReleaseVelocity(value: Float, peak: Float, velocity: Float): Float {
    // A tap shorter than a frame still gets a small crest, not a 72ms artificial hold.
    if (value >= 1f + (peak - 1f) * .55f) return velocity
    return maxOf(velocity, 48f * (peak - value))
}

internal val controlPressSpring = spring<Float>(.92f, 1600f, .0006f)
internal val controlReleaseSpring = spring<Float>(.64f, 1120f, .0006f)
internal val controlCancelSpring = spring<Float>(1f, 1600f, .0006f)

/** Interruptible source-to-surface motion. A back tap during entry starts where the surface is,
 * with its current velocity; rendering clamps bounds, so neither edge can leave the viewport. */
internal class VivianSurfaceSpring {
    private val fraction = Animatable(0f)
    private var carry = 0f
    val value: Float get() = fraction.value.coerceIn(0f, 1f)

    suspend fun animateTo(target: Float) {
        val spec = if (target == 1f) spring<Float>(.89f, 690f, .003f)
            else spring<Float>(.94f, 1050f, .004f)
        fraction.animateTo(target, spec, initialVelocity = carry) { carry = velocity }
        carry = 0f
    }

    suspend fun snapTo(target: Float) {
        carry = 0f
        fraction.snapTo(target)
    }
}
