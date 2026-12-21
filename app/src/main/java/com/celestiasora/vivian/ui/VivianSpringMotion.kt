package com.celestiasora.vivian.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// A wide row and a compact icon have different scale budgets, but both visibly move.
internal fun physicalPressPeak(hint: Float): Float =
    1f + (.065f + (hint - 1.025f) * .82f).coerceIn(.065f, .135f)

internal fun controlScale(value: Float, peak: Float): Float =
    value.coerceIn(1f - (peak - 1f) * .62f, peak + (peak - 1f) * .18f)

internal fun tapReleaseVelocity(value: Float, peak: Float, velocity: Float): Float {
    // A tap in a scrollable list may start and end inside one frame. Feed an impulse to the
    // same oscillator; never delay the app action just so the down animation can run first.
    if (value >= 1f + (peak - 1f) * .55f) return velocity
    return maxOf(velocity, 42f * (peak - value))
}

internal val controlPressSpring = spring<Float>(.78f, 1450f, .0006f)
internal val controlReleaseSpring = spring<Float>(.32f, 690f, .0006f)
internal val controlCancelSpring = spring<Float>(1f, 1600f, .0006f)
internal val surfaceEnterSpring = spring<Float>(.43f, 430f, .002f)
internal val surfaceReturnSpring = spring<Float>(.41f, 660f, .002f)

/** Keep raw displacement, including signed overshoot. Only opacity and safety budgets clamp.
 * Carry velocity through an interrupted open/close; a tap never waits for the spring to finish. */
internal class VivianSurfaceSpring {
    private val fraction = Animatable(0f)
    private var carry = 0f
    var landedOnSource by mutableStateOf(false)
        private set
    val value: Float get() = fraction.value
    val landingScale: Float get() = if (landedOnSource) 1f + (value * .60f).coerceIn(-.18f, .09f) else 1f

    suspend fun animateTo(target: Float) {
        if (target == 1f) landedOnSource = false
        fraction.animateTo(target, if (target == 1f) surfaceEnterSpring else surfaceReturnSpring,
            initialVelocity = carry) {
            carry = velocity
            if (target == 0f && value <= 0f) landedOnSource = true
        }
        carry = 0f
    }

    suspend fun snapTo(target: Float) {
        carry = 0f
        landedOnSource = false
        fraction.snapTo(target)
    }
}
