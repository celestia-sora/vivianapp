package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun shouldCloseHistoryDrawer(
    distance: Float, width: Float, leftVelocity: Float, minFlingDistance: Float, minFlingVelocity: Float,
): Boolean = width > 0f && leftVelocity > -minFlingVelocity &&
    (distance >= width * .33f || (distance >= minFlingDistance && leftVelocity >= minFlingVelocity))

@Stable
internal class HistoryDrawerDrag(private val scope: CoroutineScope) {
    var distancePx by mutableFloatStateOf(0f)
        private set
    var committed = false
        private set
    private var settling: Job? = null

    fun reset() {
        settling?.cancel()
        settling = null
        distancePx = 0f
        committed = false
    }

    fun grab(): Float {
        settling?.cancel()
        return distancePx
    }

    fun move(distance: Float, width: Float) {
        distancePx = distance.coerceIn(0f, width)
    }

    fun settle(width: Float, close: Boolean, leftVelocity: Float = 0f, onClosed: () -> Unit) {
        settling?.cancel()
        committed = close
        val target = if (close) width else 0f
        if (!ValueAnimator.areAnimatorsEnabled() || distancePx == target) {
            distancePx = target
            if (close) onClosed()
            return
        }
        settling = scope.launch {
            animate(distancePx, target, initialVelocity = leftVelocity,
                animationSpec = spring(dampingRatio = .93f, stiffness = 540f)) { value, _ ->
                move(value, width)
            }
            distancePx = target
            if (close) onClosed()
        }
    }
}

@Composable
internal fun rememberHistoryDrawerDrag(visible: Boolean, widthPx: Float): HistoryDrawerDrag {
    val scope = rememberCoroutineScope()
    val drag = remember(scope) { HistoryDrawerDrag(scope) }
    LaunchedEffect(visible, widthPx) {
        if (visible) drag.reset()
    }
    return drag
}

/** Attach outside the translated graphics layer so pointer deltas stay in fixed coordinates. */
@Composable
internal fun Modifier.historyDrawerCloseSwipe(
    enabled: Boolean, widthPx: Float, drag: HistoryDrawerDrag, onDismiss: () -> Unit,
): Modifier {
    if (!enabled) return this
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val leftGuard = maxOf(WindowInsets.systemGestures.getLeft(density, direction), with(density) { 24.dp.roundToPx() })
    val minFlingDistance = with(density) { 24.dp.toPx() }
    val minFlingVelocity = with(density) { 680.dp.toPx() }
    val maxFlingVelocity = with(density) { 2600.dp.toPx() }
    val haptics = LocalHapticFeedback.current
    val dismiss by rememberUpdatedState(onDismiss)

    return pointerInput(drag, widthPx, leftGuard, minFlingDistance, minFlingVelocity, maxFlingVelocity) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
            if (drag.committed || down.type != PointerType.Touch ||
                !chatDrawerSwipeCanStart(down.position.x, size.width, leftGuard, rightGuard = 0)
            ) return@awaitEachGesture

            val velocity = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
            var grabbed = false
            var initial = 0f
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    if (event.changes.any { it.id != down.id && (it.pressed || it.previousPressed) }) break
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    val delta = change.position - down.position
                    val left = -delta.x
                    velocity.addPosition(change.uptimeMillis, change.position)
                    if (!change.pressed) {
                        if (grabbed && change.changedToUp()) {
                            val speed = (-velocity.calculateVelocity().x).coerceIn(-maxFlingVelocity, maxFlingVelocity)
                            drag.move(initial + left, widthPx)
                            val close = shouldCloseHistoryDrawer(drag.distancePx, widthPx, speed, minFlingDistance, minFlingVelocity)
                            change.consume()
                            grabbed = false
                            if (close) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            drag.settle(widthPx, close, speed) { dismiss() }
                        }
                        break
                    }
                    if (!grabbed) {
                        when (chatDrawerSwipeAxis(left, delta.y, viewConfiguration.touchSlop)) {
                            DrawerSwipeAxis.WAIT -> continue
                            DrawerSwipeAxis.OTHER -> break
                            DrawerSwipeAxis.RIGHT -> {
                                initial = drag.grab()
                                grabbed = true
                            }
                        }
                    }
                    if (abs(delta.y) > abs(left) + viewConfiguration.touchSlop) break
                    drag.move(initial + left, widthPx)
                    change.consume()
                }
            } finally {
                if (grabbed) drag.settle(widthPx, close = false) { }
            }
        }
    }
}
