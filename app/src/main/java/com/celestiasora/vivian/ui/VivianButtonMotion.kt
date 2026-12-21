package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Separate motion pixels from the click target so the card, icon, or tile scales independently. */
internal class VivianControlPress(
    val interactions: MutableInteractionSource,
    val visual: Modifier,
    private val activated: (HapticFeedbackType?) -> Unit,
) {
    fun bounce() = activated(null)
    fun activate(type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) = activated(type)
}

@Composable
internal fun rememberVivianControlPress(
    enabled: Boolean = true,
    scaleUp: Float = 1.09f,
): VivianControlPress {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val peak = physicalPressPeak(scaleUp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    var pulse by remember { mutableIntStateOf(0) }
    val scale = remember { Animatable(1f) }
    val velocity = remember { floatArrayOf(0f) }
    var served by remember { mutableIntStateOf(0) }
    LaunchedEffect(pressed, pulse, enabled, motion, peak) {
        if (!enabled || !motion) {
            served = pulse
            velocity[0] = 0f
            scale.snapTo(1f)
        } else {
            val activated = !pressed && pulse != served
            if (activated) served = pulse
            val speed = if (activated) tapReleaseVelocity(scale.value, peak, velocity[0]) else velocity[0]
            val spec = when {
                pressed -> controlPressSpring
                activated -> controlReleaseSpring
                else -> controlCancelSpring
            }
            scale.animateTo(if (pressed) peak else 1f, spec, initialVelocity = speed) {
                velocity[0] = this.velocity
            }
            velocity[0] = 0f
        }
    }
    val haptic = LocalHapticFeedback.current
    val visual = Modifier.graphicsLayer {
        val amount = if (motion && enabled) controlScale(scale.value, peak) else 1f
        scaleX = amount
        scaleY = amount
    }
    return VivianControlPress(source, visual) { type ->
        if (type != null) haptic.performHapticFeedback(type)
        if (motion) pulse++
    }
}

/** The finger target and the measured anchor stay put. Only this button's pixels grow. */
@Composable
internal fun VivianGrowthButton(
    action: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onAnchor: ((Rect) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) = VivianGrowthAction(action, modifier.size(48.dp), enabled, onAnchor, content)

@Composable
internal fun VivianGrowthAction(
    action: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onAnchor: ((Rect) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val press = rememberVivianControlPress(enabled)
    Box(
        modifier.size(48.dp).clickable(
            interactionSource = press.interactions, indication = null, enabled = enabled, role = Role.Button,
        ) {
            press.activate()
            action()
        },
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true,
    ) {
        val measure = if (onAnchor == null) Modifier else Modifier.onGloballyPositioned {
            onAnchor(Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())))
        }
        Box(measure, contentAlignment = Alignment.Center, propagateMinConstraints = true) {
            Box(press.visual, contentAlignment = Alignment.Center, content = content)
        }
    }
}

internal fun placeVivianMenu(source: Rect, menu: IntSize, host: IntSize, inset: Float, gap: Float): Rect {
    val width = menu.width.toFloat()
    val height = menu.height.toFloat()
    val minX = inset.coerceAtMost((host.width - width).coerceAtLeast(0f))
    val minY = inset.coerceAtMost((host.height - height).coerceAtLeast(0f))
    val maxX = (host.width - inset - width).coerceAtLeast(minX)
    val maxY = (host.height - inset - height).coerceAtLeast(minY)
    val x = (source.center.x - width / 2).coerceIn(minX, maxX)
    val above = source.top - gap - height
    val below = source.bottom + gap
    val y = when {
        above >= minY -> above
        below <= maxY -> below
        source.center.y >= host.height / 2f -> above
        else -> below
    }.coerceIn(minY, maxY)
    return Rect(x, y, x + width, y + height)
}

internal fun vivianMenuBounds(from: Rect, to: Rect, fraction: Float): Rect {
    if (!fraction.isFinite()) return from
    // Within the main stroke follow the measured source exactly. Past either end, compress the
    // residual into local, centre-anchored stretch, not a large fling beyond the screen.
    if (fraction > 1f || fraction < 0f) {
        val grow = fraction > 1f
        val end = if (grow) to else from
        val delta = if (grow) ((fraction - 1f) * .29f).coerceAtMost(.095f)
            else (fraction * .60f).coerceAtLeast(-.18f)
        val halfX = end.width * delta * .5f
        val halfY = end.height * delta * .5f
        return Rect(end.left - halfX, end.top - halfY, end.right + halfX, end.bottom + halfY)
    }
    fun move(start: Float, end: Float) = start + (end - start) * fraction
    return Rect(move(from.left, to.left), move(from.top, to.top), move(from.right, to.right), move(from.bottom, to.bottom))
}

/** Keep the popover inside its host on compact devices, even at the spring's first crest. */
internal fun fittedMenuFrame(rect: Rect, viewport: IntSize): Rect {
    val w = rect.width.coerceIn(0f, viewport.width.toFloat())
    val h = rect.height.coerceIn(0f, viewport.height.toFloat())
    val x = (rect.center.x - w * .5f).coerceIn(0f, viewport.width - w)
    val y = (rect.center.y - h * .5f).coerceIn(0f, viewport.height - h)
    return Rect(x, y, x + w, y + h)
}

/**
 * True source-to-surface morph, rather than animating a bottom sheet. The content is measured once, then transformed with
 * the elastic outline. No per-frame remeasurement or second, independently timed bounce.
 * Keep it in the existing window so pressing + does not move the composer by closing the IME.
 */
@Composable
internal fun VivianSourceMenu(
    open: Boolean,
    anchor: Rect?,
    title: String,
    fill: Color,
    border: Color,
    width: Dp,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
    onClosed: () -> Unit = {},
    backdrop: VivianMenuBackdrop? = null,
    content: @Composable ColumnScope.(canActivate: Boolean) -> Unit,
) {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val progress = remember { VivianSurfaceSpring() }
    var retained by remember { mutableStateOf(false) }
    var measured by remember { mutableStateOf(IntSize.Zero) }
    var hostOrigin by remember { mutableStateOf<Offset?>(null) }
    val closed by rememberUpdatedState(onClosed)
    val dismiss by rememberUpdatedState(onDismiss)
    val ready = anchor != null && hostOrigin != null && measured.width > 0 && measured.height > 0
    val canActivate by remember(open, motion, ready) {
        derivedStateOf { open && ready && (!motion || progress.value > .78f) }
    }

    LaunchedEffect(open, ready, motion) {
        if (open) {
            retained = true
            if (ready) {
                if (motion) progress.animateTo(1f)
                else progress.snapTo(1f)
            }
        } else if (retained) {
            if (motion && ready) progress.animateTo(0f)
            else progress.snapTo(0f)
            retained = false
            measured = IntSize.Zero
            hostOrigin = null
            closed()
        }
    }

    if ((!open && !retained) || anchor == null) return
    BackHandler { if (open) dismiss() }
    Box(modifier) {
        BoxWithConstraints(
            Modifier.fillMaxSize().onGloballyPositioned { hostOrigin = it.positionInRoot() },
        ) {
            val margin = 10.dp
            val density = LocalDensity.current
            val viewportSize = IntSize(constraints.maxWidth, constraints.maxHeight)
            val at = hostOrigin?.let { anchor.translate(Offset(-it.x, -it.y)) }
            val target = if (at == null || !ready) Rect.Zero else with(density) {
                placeVivianMenu(at, measured, viewportSize, margin.toPx(), 7.dp.toPx())
            }
            val opacityLimit = .35f
            val hiddenContent = !canActivate
            // No visual backdrop; this only routes the single outside tap to dismissal.
            Box(Modifier.matchParentSize().pointerInput(open) {
                detectTapGestures { if (open) dismiss() }
            })
            if (at != null && ready) {
                val tile = backdrop?.let { menuLensTile(at, target, viewportSize, it.overscan) }
                Canvas(Modifier.matchParentSize()) {
                    val p = if (motion) progress.value else if (open) 1f else 0f
                    val rect = fittedMenuFrame(vivianMenuBounds(at, target, p), viewportSize)
                    val r = minOf(at.width, at.height) / 2f + (22.dp.toPx() - minOf(at.width, at.height) / 2f) * p.coerceIn(0f, 1f)
                    val opacity = if (motion) (.11f + p * .89f).coerceIn(0f, 1f) else 1f
                    val root = hostOrigin
                    val glass = backdrop != null && tile != null && root != null && drawMenuLens(backdrop, root, tile, rect, r)
                    // Opaque fallback at rest. A legible tint sits over true live detail only on supported hosts.
                    drawRoundRect(fill.copy(alpha = (if (glass) .76f else 1f) * opacity), rect.topLeft, rect.size, CornerRadius(r, r))
                    drawRoundRect(border.copy(alpha = border.alpha * opacity), rect.topLeft, rect.size,
                        CornerRadius(r, r), style = Stroke(1.dp.toPx()))
                }
            }
            val panelWidth = minOf(width, (maxWidth - margin * 2).coerceAtLeast(0.dp))
            val panelHeight = (maxHeight - margin * 2).coerceAtLeast(0.dp)
            Column(
                Modifier.absoluteOffset { IntOffset(target.left.roundToInt(), target.top.roundToInt()) }
                    .width(panelWidth).heightIn(max = panelHeight).onSizeChanged { measured = it }
                    .graphicsLayer {
                        val p = if (motion) progress.value else if (open) 1f else 0f
                        if (ready && at != null && target.width > 0f && target.height > 0f) {
                            val frame = fittedMenuFrame(vivianMenuBounds(at, target, p), viewportSize)
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                            scaleX = frame.width / target.width
                            scaleY = frame.height / target.height
                            translationX = frame.left - target.left
                            translationY = frame.top - target.top
                        }
                        alpha = if (ready) ((p - opacityLimit) / (1f - opacityLimit)).coerceIn(0f, 1f) else 0f
                    }
                    .then(if (hiddenContent) Modifier.clearAndSetSemantics { hideFromAccessibility() }
                        else Modifier.semantics {
                            paneTitle = title
                            dismiss { dismiss(); true }
                        })
                    .pointerInput(Unit) { detectTapGestures {} }
                    .verticalScroll(rememberScrollState()),
                content = { content(canActivate) },
            )
        }
    }
}
