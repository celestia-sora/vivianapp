package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import com.celestiasora.vivian.data.Screen

internal data class MorePanelSource(val id: String, val bounds: Rect, val radiusPx: Float, val fill: Color)
internal class MorePanelLaunch(val screen: Screen, val source: MorePanelSource?, val personality: Boolean)

internal fun LayoutCoordinates.morePanelSource(id: String, radiusPx: Float, fill: Color): MorePanelSource? {
    if (!isAttached) return null
    return boundsInRoot().takeIf(::isUsablePanelBounds)?.let { MorePanelSource(id, it, radiusPx, fill) }
}

private fun isUsablePanelBounds(rect: Rect): Boolean =
    rect.left.isFinite() && rect.top.isFinite() && rect.width.isFinite() && rect.height.isFinite() &&
        rect.width >= 1f && rect.height >= 1f

/** Hand the final compression to the real source tile (icon and label included), not an opaque
 * empty copy of its background. Neither its measured bounds nor other tiles move. */
internal class MoreSourceLanding(val id: String, val spring: VivianSurfaceSpring)
internal val LocalMoreSourceLanding = compositionLocalOf<MoreSourceLanding?> { null }

@Composable
internal fun Modifier.sourceLanding(id: String): Modifier {
    val landing = LocalMoreSourceLanding.current?.takeIf { it.id == id } ?: return this
    return graphicsLayer {
        scaleX = landing.spring.landingScale
        scaleY = scaleX
    }
}

internal data class MorePanelTransform(
    val scaleX: Float = 1f, val scaleY: Float = 1f, val x: Float = 0f, val y: Float = 0f,
)

/** Root coordinates account for differences between the menu's dock and the destination's dock. */
internal fun morePanelTransform(source: Rect, destination: Rect, progress: Float): MorePanelTransform {
    if (!isUsablePanelBounds(source) || !isUsablePanelBounds(destination) || !progress.isFinite()) {
        return MorePanelTransform()
    }
    val frame = vivianMenuBounds(source, destination, progress)
    return MorePanelTransform(
        frame.width / destination.width, frame.height / destination.height,
        frame.left - destination.left, frame.top - destination.top,
    )
}

/** Only the destination is transformed. Its layout, and the menu beneath it, do not relayout per frame. */
@Composable
internal fun MorePanelMotionSurface(
    source: MorePanelSource?,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    landing: VivianSurfaceSpring? = null,
    content: @Composable () -> Unit,
) {
    if (source == null) {
        Box(modifier) { content() }
        return
    }
    var destination by remember { mutableStateOf<Rect?>(null) }
    Box(modifier.clipToBounds().onGloballyPositioned {
        val origin: Offset = it.positionInRoot()
        destination = Rect(origin, Size(it.size.width.toFloat(), it.size.height.toFloat()))
            .takeIf(::isUsablePanelBounds)
    }) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            val p = progress()
            val at = destination
            if (at == null) {
                alpha = 0f
            } else {
                val motion = morePanelTransform(source.bounds, at, p)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = motion.scaleX
                scaleY = motion.scaleY
                translationX = motion.x
                translationY = motion.y
                if (landing != null) alpha = if (landing.landedOnSource) 0f else (p / .14f).coerceIn(0f, 1f)
                if (p < .999f) {
                    // Correct the radius for the layer's scale; avoid a square first/last frame.
                    val radius = source.radiusPx * (1f - p) / minOf(motion.scaleX, motion.scaleY).coerceAtLeast(.013f)
                    shape = RoundedCornerShape(radius.toDp())
                    clip = true
                }
            }
        }) {
            Box(Modifier.matchParentSize().background(source.fill))
            Box(Modifier.fillMaxSize().graphicsLayer {
                // Let the new surface expand before revealing dense destination content.
                alpha = ((progress() - .06f) / .55f).coerceIn(0f, 1f)
            }) { content() }
        }
    }
}

/** Chat swipe / ordinary menu keeps the original lateral drawer; More's own header button morphs. */
@Composable
internal fun MoreDrawerMotion(
    visible: Boolean,
    source: MorePanelSource?,
    width: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val animate = ValueAnimator.areAnimatorsEnabled()
    if (source == null) {
        if (animate) {
            AnimatedVisibility(visible, modifier,
                enter = slideInHorizontally(spring(dampingRatio = 1f, stiffness = 780f)) { -it },
                exit = slideOutHorizontally(spring(dampingRatio = 1f, stiffness = 1100f)) { -it }) { content() }
        } else if (visible) {
            Box(modifier) { content() }
        }
        return
    }
    if (!animate) {
        if (visible) Box(modifier) { content() }
        return
    }
    val progress = remember(source) { VivianSurfaceSpring() }
    var retained by remember(source) { mutableStateOf(false) }
    LaunchedEffect(visible, source) {
        if (visible) {
            retained = true
            progress.animateTo(1f)
        } else if (retained) {
            progress.animateTo(0f)
            retained = false
        }
    }
    if (visible || retained) {
        MorePanelMotionSurface(source, { progress.value }, modifier.width(width).fillMaxSize()) { content() }
    }
}
