package com.celestiasora.vivian.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal enum class DrawerSwipeAxis { WAIT, RIGHT, OTHER }

private const val RightDominance = 1.35f

internal fun chatDrawerSwipeAxis(dx: Float, dy: Float, slop: Float): DrawerSwipeAxis = when {
    abs(dx) <= slop && abs(dy) <= slop -> DrawerSwipeAxis.WAIT
    dx > slop && dx >= abs(dy) * RightDominance -> DrawerSwipeAxis.RIGHT
    else -> DrawerSwipeAxis.OTHER
}

internal fun chatDrawerSwipeCanStart(x: Float, width: Int, leftGuard: Int, rightGuard: Int): Boolean =
    x >= leftGuard && x < width - rightGuard

internal fun chatDrawerSwipeShouldOpen(dx: Float, dy: Float, distance: Float): Boolean =
    dx >= distance && dx >= abs(dy) * RightDominance

/** A physical right swipe on the message viewport; don't exclude any system-gesture region. */
@Composable
internal fun Modifier.chatDrawerSwipe(
    enabled: Boolean, allowChildPress: Boolean = false, onOpen: () -> Unit,
): Modifier {
    if (!enabled) return this
    val open by rememberUpdatedState(onOpen)
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val gestures = WindowInsets.systemGestures
    val fallback = with(density) { 24.dp.roundToPx() }
    val leftGuard = maxOf(fallback, gestures.getLeft(density, direction))
    val rightGuard = maxOf(fallback, gestures.getRight(density, direction))
    val distance = with(density) { 72.dp.toPx() }
    return pointerInput(leftGuard, rightGuard, distance, allowChildPress) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = !allowChildPress, pass = PointerEventPass.Main)
            if (down.type != PointerType.Touch ||
                !chatDrawerSwipeCanStart(down.position.x, size.width, leftGuard, rightGuard)
            ) return@awaitEachGesture

            var right = false
            while (true) {
                // At Main, the message and the scrolling child get first refusal.
                val event = awaitPointerEvent(PointerEventPass.Main)
                if (event.changes.any { it.id != down.id && (it.pressed || it.previousPressed) }) break
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break

                val delta = change.position - down.position
                if (!change.pressed) {
                    if (right && change.changedToUp() && chatDrawerSwipeShouldOpen(delta.x, delta.y, distance)) {
                        change.consume()
                        open()
                    }
                    break
                }
                if (!right) {
                    when (chatDrawerSwipeAxis(delta.x, delta.y, viewConfiguration.touchSlop)) {
                        DrawerSwipeAxis.WAIT -> continue
                        DrawerSwipeAxis.OTHER -> break
                        DrawerSwipeAxis.RIGHT -> right = true
                    }
                }
                // An apparent swipe that changes into a vertical motion should not hold the list.
                if (delta.x <= 0f || abs(delta.y) > delta.x) break
                change.consume()
            }
        }
    }
}
