package com.celestiasora.vivian.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

internal object DockDrag {
    private const val LAST = 2f

    fun move(position: Float, deltaPx: Float, stepPx: Float): Float {
        if (!position.isFinite()) return 0f
        if (!deltaPx.isFinite() || !stepPx.isFinite() || stepPx <= 0f) return position.coerceIn(0f, LAST)
        return (position + deltaPx / stepPx).coerceIn(0f, LAST)
    }

    fun begin(contactPx: Float, position: Float, cellPx: Float, stepPx: Float): Float {
        if (!contactPx.isFinite() || !position.isFinite() || stepPx <= 0f || !stepPx.isFinite()) return position.coerceIn(0f, LAST)
        val touched = ((contactPx - cellPx / 2f) / stepPx)
        val grabbedHighlight = abs(contactPx - (position * stepPx + cellPx / 2f)) <= cellPx / 2f
        return (if (grabbedHighlight) position else touched).coerceIn(0f, LAST)
    }

    fun release(position: Float, tabsPerSecond: Float, fallback: Int): Int {
        val projected = if (tabsPerSecond.isFinite()) (tabsPerSecond * .10f).coerceIn(-.42f, .42f) else 0f
        return settle(position + projected, fallback)
    }

    fun settle(position: Float, fallback: Int): Int =
        if (position.isFinite()) position.coerceIn(0f, LAST).roundToInt() else fallback.coerceIn(0, LAST.toInt())
}

private data class DockRelease(val position: Float, val speed: Float)

internal enum class VivianDockTab { CHAT, COMPANION, MORE }

/** Screen chrome, not a floating island. Only release of an intentional axis drag changes screen. */
@Composable
internal fun VivianTouchDock(
    active: VivianDockTab,
    dark: Boolean,
    expanded: Boolean,
    tabLabels: List<String>,
    onSelect: (VivianDockTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = VivianDockTab.entries
    val haptic = LocalHapticFeedback.current
    val latestSelect by rememberUpdatedState(onSelect)
    val latestHaptic by rememberUpdatedState(haptic)
    val activeIndex by rememberUpdatedState(active.ordinal)
    val animated = remember { Animatable(active.ordinal.toFloat()) }
    var dragged by remember { mutableStateOf<Float?>(null) }
    var release by remember { mutableStateOf<DockRelease?>(null) }
    val cellWidth = if (expanded) 56.dp else 66.dp
    val cellHeight = if (expanded) 52.dp else 44.dp
    val gap = if (expanded) 8.dp else 14.dp
    val step = if (expanded) cellHeight + gap else cellWidth + gap
    val stepPx = with(LocalDensity.current) { step.toPx() }
    val cellPx = with(LocalDensity.current) { (if (expanded) cellHeight else cellWidth).toPx() }
    val trackWidth = if (expanded) cellWidth else cellWidth * tabs.size + gap * (tabs.size - 1)
    val trackHeight = if (expanded) cellHeight * tabs.size + gap * (tabs.size - 1) else cellHeight
    val base = if (dark) Color(0xFF19191B) else Color(0xFFFFF6FA)
    val fill = if (dark) Color(0xFF493A44) else Color(0xFFF8D9E9)
    val selected = if (dark) Color(0xFFF5C4DC) else Color(0xFFA33567)
    val idle = if (dark) Color(0xFFCABDCA) else Color(0xFF604A57)

    LaunchedEffect(active, dragged != null) {
        if (dragged != null) return@LaunchedEffect
        val handoff = release
        val momentum = handoff?.speed ?: animated.velocity
        handoff?.let { animated.snapTo(it.position) }
        release = null
        animated.animateTo(active.ordinal.toFloat(), spring(dampingRatio = .84f, stiffness = 450f),
            initialVelocity = momentum)
    }

    fun navigate(index: Int) {
        if (index == activeIndex) return
        latestHaptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        latestSelect(tabs[index])
    }

    val dragModifier = Modifier.pointerInput(expanded, stepPx, cellPx) {
        var tracking = VelocityTracker()
        fun begin() { tracking = VelocityTracker() }
        fun move(change: PointerInputChange, delta: Float) {
            if (dragged == null) {
                val contact = (if (expanded) change.position.y else change.position.x) - delta
                dragged = DockDrag.begin(contact, release?.position ?: animated.value, cellPx, stepPx)
                release = null
            }
            tracking.addPosition(change.uptimeMillis, change.position)
            dragged = DockDrag.move(dragged ?: activeIndex.toFloat(), delta, stepPx)
        }
        fun finish(commit: Boolean) {
            val end = dragged ?: return
            val velocity = tracking.calculateVelocity()
            val speed = ((if (expanded) velocity.y else velocity.x) / stepPx)
                .takeIf { it.isFinite() }?.coerceIn(-8f, 8f) ?: 0f
            val momentum = if (commit) speed else 0f
            release = DockRelease(end, momentum)
            if (commit) navigate(DockDrag.release(end, momentum, activeIndex))
            dragged = null
        }
        if (expanded) {
            detectVerticalDragGestures(
                onDragStart = { begin() },
                onDragCancel = { finish(false) },
                onDragEnd = { finish(true) },
            ) { change, amount -> change.consume(); move(change, amount) }
        } else {
            detectHorizontalDragGestures(
                onDragStart = { begin() },
                onDragCancel = { finish(false) },
                onDragEnd = { finish(true) },
            ) { change, amount -> change.consume(); move(change, amount) }
        }
    }

    @Composable fun TabCell(index: Int) {
        val tab = tabs[index]
        val activeForColor = if (dragged == null) active.ordinal else DockDrag.settle(dragged!!, active.ordinal)
        val label = tabLabels.getOrNull(index) ?: tab.name
        Column(
            Modifier.size(cellWidth, cellHeight).clip(CircleShape).testTag("vivian-dock-${tab.name.lowercase()}")
                .selectable(selected = tab == active, role = Role.Tab, onClick = { navigate(index) })
                .semantics { contentDescription = label },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val ink = if (index == activeForColor) selected else idle
            DockMark(tab, ink, if (expanded) Modifier.size(20.dp) else Modifier.size(25.dp))
            if (expanded) Text(label, color = ink, fontSize = 10.sp, maxLines = 1)
        }
    }

    val container = if (expanded) Modifier.width(72.dp).fillMaxHeight()
    else Modifier.fillMaxWidth().navigationBarsPadding().height(60.dp)
    Box(modifier.background(base).then(container), contentAlignment = if (expanded) Alignment.TopCenter else Alignment.Center) {
        Box(Modifier.size(trackWidth, trackHeight).then(dragModifier).selectableGroup()) {
            val position = (dragged ?: release?.position ?: animated.value).coerceIn(0f, 2f)
            val offset = step * position
            Box(
                Modifier.offset(x = if (expanded) 0.dp else offset, y = if (expanded) offset else 0.dp)
                    .size(cellWidth, cellHeight).background(fill, CircleShape)
            )
            if (expanded) Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                tabs.indices.forEach { TabCell(it) }
            } else Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                tabs.indices.forEach { TabCell(it) }
            }
        }
    }
}

// Lucide icon vectors from the web design reference; license in res/raw/lucide_license.txt.
private const val MessageOutline = "M2.992 16.342a2 2 0 0 1 .094 1.167l-1.065 3.29a1 1 0 0 0 1.236 1.168l3.413-.998a2 2 0 0 1 1.099.092 10 10 0 1 0-4.777-4.719"
private const val HeartOutline = "M7.828 13.07A3 3 0 0 1 12 8.764a3 3 0 0 1 5.004 2.224 3 3 0 0 1-.832 2.083l-3.447 3.62a1 1 0 0 1-1.45-.001z"

@Composable
private fun DockMark(tab: VivianDockTab, ink: Color, modifier: Modifier) {
    val speech = remember { PathParser().parsePathString(MessageOutline).toPath() }
    val heart = remember { PathParser().parsePathString(HeartOutline).toPath() }
    Canvas(modifier) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (tab == VivianDockTab.MORE) {
                drawRoundRect(ink, Offset(3f, 3f), Size(18f, 18f), CornerRadius(2f), style = stroke)
                drawLine(ink, Offset(3f, 12f), Offset(21f, 12f), 2f, StrokeCap.Round)
                drawLine(ink, Offset(12f, 3f), Offset(12f, 21f), 2f, StrokeCap.Round)
            } else {
                drawPath(speech, ink, style = stroke)
                if (tab == VivianDockTab.COMPANION) drawPath(heart, ink, style = stroke)
            }
        }
    }
}
