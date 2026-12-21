package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor

internal fun allowVivianGlass(api: Int, hardware: Boolean, reduced: Boolean, lowRam: Boolean,
                             powerSave: Boolean, animators: Boolean) =
    api >= 31 && hardware && !reduced && !lowRam && !powerSave && animators

/** One filtered tile, sized to the union of the trigger and the menu; no full-screen blur target. */
internal fun menuLensTile(from: Rect, to: Rect, host: IntSize, overscan: Int): IntRect {
    val dx = overscan.coerceAtLeast(0)
    return IntRect(
        (floor(minOf(from.left, to.left)).toInt() - dx).coerceIn(0, host.width),
        (floor(minOf(from.top, to.top)).toInt() - dx).coerceIn(0, host.height),
        (ceil(maxOf(from.right, to.right)).toInt() + dx).coerceIn(0, host.width),
        (ceil(maxOf(from.bottom, to.bottom)).toInt() + dx).coerceIn(0, host.height),
    )
}

internal class VivianMenuBackdrop(val source: GraphicsLayer, val lens: GraphicsLayer, val overscan: Int) {
    var origin by mutableStateOf<Offset?>(null)
    val clip = Path()
}

private const val APPEARANCE = "vivian_glass_appearance"
internal fun prefersSolidMenus(context: Context) =
    context.getSharedPreferences(APPEARANCE, Context.MODE_PRIVATE).getBoolean("solid_menus", false)

internal fun setSolidMenus(context: Context, solid: Boolean) {
    context.getSharedPreferences(APPEARANCE, Context.MODE_PRIVATE).edit().putBoolean("solid_menus", solid).apply()
}

/** Only a visible, entirely Compose-drawn slot opts in. Native model/camera surfaces never enter here. */
@Composable
internal fun rememberMenuBackdrop(active: Boolean): VivianMenuBackdrop? {
    if (!active) return null
    val context = LocalContext.current
    val view = LocalView.current
    val allowed = remember(context, view) {
        allowVivianGlass(Build.VERSION.SDK_INT, view.isHardwareAccelerated, prefersSolidMenus(context),
            context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true,
            context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true,
            ValueAnimator.areAnimatorsEnabled())
    }
    if (!allowed) return null
    val source = rememberGraphicsLayer()
    val lens = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { 13.dp.toPx() }
    return remember(source, lens, radius) {
        lens.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
        VivianMenuBackdrop(source, lens, ceil(radius * 2f).toInt())
    }
}

/** Records drawing commands only; no bitmap, PixelCopy, capture permission, or extra composition. */
internal fun Modifier.menuBackdropSource(backdrop: VivianMenuBackdrop?): Modifier {
    if (backdrop == null) return this
    return onGloballyPositioned { backdrop.origin = it.positionInRoot() }.drawWithContent {
        backdrop.source.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.source)
    }
}

/** Draw clipped live source first; the caller paints tint, stroke, and finally crisp menu controls. */
internal fun DrawScope.drawMenuLens(backdrop: VivianMenuBackdrop, hostOrigin: Offset, tile: IntRect,
                                    rect: Rect, radius: Float): Boolean {
    val origin = backdrop.origin ?: return false
    if (tile.width <= 0 || tile.height <= 0 || backdrop.source.size == IntSize.Zero) return false
    val px = tile.left.toFloat()
    val py = tile.top.toFloat()
    backdrop.lens.record(size = IntSize(tile.width, tile.height)) {
        translate(origin.x - hostOrigin.x - px, origin.y - hostOrigin.y - py) { drawLayer(backdrop.source) }
    }
    backdrop.clip.reset()
    backdrop.clip.addRoundRect(RoundRect(rect, CornerRadius(radius, radius)))
    clipPath(backdrop.clip) { translate(px, py) { drawLayer(backdrop.lens) } }
    return true
}
