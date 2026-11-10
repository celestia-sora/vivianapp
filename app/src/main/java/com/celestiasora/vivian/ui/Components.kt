package com.celestiasora.vivian.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.ui.theme.Blush
import com.celestiasora.vivian.ui.theme.Lavender
import com.celestiasora.vivian.ui.theme.LavenderSoft
import com.celestiasora.vivian.ui.theme.Mint
import com.celestiasora.vivian.ui.theme.Orchid
import com.celestiasora.vivian.ui.theme.Plum
import com.celestiasora.vivian.ui.theme.PlumDeep
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun StageBackground(
    scene: ImageBitmap?,
    modifier: Modifier = Modifier,
    showScene: Boolean = true,
) {
    val light = isLightTheme()
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (light) {
                            listOf(
                                Color(0xFFF8F3FF),
                                Color(0xFFEFE4FC),
                                Color(0xFFDDCCF3),
                                Color(0xFFF6F0FF),
                            )
                        } else {
                            listOf(
                                Color(0xFF0C0711),
                                Color(0xFF23102D),
                                Color(0xFF3B1B4B),
                                Color(0xFF120A17),
                            )
                        }
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Orchid.copy(alpha = if (light) 0.20f else 0.34f),
                            Color.Transparent,
                        ),
                        center = Offset(0.72f, 0.08f),
                        radius = 1_200f,
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Lavender.copy(alpha = if (light) 0.35f else 0.20f),
                            Color.Transparent,
                        ),
                        center = Offset(0.12f, 0.42f),
                        radius = 900f,
                    )
                )
        )
        if (showScene && scene != null) {
            androidx.compose.foundation.Image(
                bitmap = scene,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            if (light) {
                                // Frost the photo so the dark-on-light palette stays readable.
                                listOf(
                                    Color(0xFFF8F3FF).copy(alpha = 0.74f),
                                    Color(0xFFF8F3FF).copy(alpha = 0.58f),
                                    Color(0xFFEFE4FC).copy(alpha = 0.82f),
                                )
                            } else {
                                listOf(
                                    Color.Black.copy(alpha = 0.34f),
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.62f),
                                )
                            }
                        )
                    )
            )
        }
        FloatingMotes()
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (light) {
                            listOf(
                                Color.White.copy(alpha = 0.30f),
                                Color.Transparent,
                                Color(0xFFD8C4F0).copy(alpha = 0.35f),
                            )
                        } else {
                            listOf(
                                PlumDeep.copy(alpha = 0.45f),
                                Color.Transparent,
                                PlumDeep.copy(alpha = 0.55f),
                            )
                        }
                    )
                )
        )
    }
}

@Composable
private fun FloatingMotes() {
    val transition = rememberInfiniteTransition(label = "motes")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
        label = "mote-phase",
    )
    Canvas(Modifier.fillMaxSize()) {
        val random = Random(7)
        repeat(30) { index ->
            val startX = random.nextFloat()
            val startY = random.nextFloat()
            val drift = sin((phase * 2f * PI + index * 0.7f)).toFloat()
            val radius = (0.7f + random.nextFloat() * 1.9f).dp.toPx()
            val y = ((startY - phase * 0.09f + index * 0.013f) % 1f + 1f) % 1f
            val alpha = 0.06f + random.nextFloat() * 0.16f
            drawCircle(
                color = if (index % 4 == 0) Lavender.copy(alpha = alpha) else Orchid.copy(alpha = alpha),
                radius = radius,
                center = Offset(
                    x = startX * size.width + drift * 18.dp.toPx(),
                    y = y * size.height,
                ),
            )
        }
    }
}

@Composable
fun VivianOrb(
    size: Dp,
    speaking: Boolean = false,
    thinking: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val breathe by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            tween(if (speaking) 700 else 3_200, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "orb-breathe",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(if (thinking) 6_000 else 26_000, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "orb-spin",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (thinking) 900 else 2_400, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "orb-pulse",
    )

    Canvas(
        modifier
            .size(size * breathe)
            .clip(CircleShape)
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Orchid.copy(alpha = 0.50f * pulse),
                    Orchid.copy(alpha = 0.16f),
                    Color.Transparent,
                ),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = radius * 0.80f,
            center = center,
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    LavenderSoft,
                    Lavender,
                    Orchid,
                    Color(0xFF8B5AA8),
                ),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius),
            ),
            radius = radius * 0.56f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = radius * 0.15f,
            center = Offset(center.x - radius * 0.18f, center.y - radius * 0.20f),
        )
        rotate(spin) {
            drawArc(
                color = LavenderSoft.copy(alpha = 0.55f),
                startAngle = 0f,
                sweepAngle = 74f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.84f, center.y - radius * 0.84f),
                size = Size(radius * 1.68f, radius * 1.68f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = Blush.copy(alpha = 0.42f),
                startAngle = 190f,
                sweepAngle = 42f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.68f, center.y - radius * 0.68f),
                size = Size(radius * 1.36f, radius * 1.36f),
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        val sparkleAlpha = 0.35f + pulse * 0.55f
        drawCircle(
            color = Color.White.copy(alpha = sparkleAlpha),
            radius = radius * 0.035f,
            center = Offset(center.x + radius * 0.52f, center.y - radius * 0.55f),
        )
        drawCircle(
            color = LavenderSoft.copy(alpha = sparkleAlpha * 0.8f),
            radius = radius * 0.024f,
            center = Offset(center.x - radius * 0.60f, center.y + radius * 0.42f),
        )
        drawCircle(
            color = Blush.copy(alpha = sparkleAlpha * 0.7f),
            radius = radius * 0.020f,
            center = Offset(center.x + radius * 0.34f, center.y + radius * 0.63f),
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    content: @Composable () -> Unit,
) {
    val light = isLightTheme()
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (light) Color.White.copy(alpha = 0.66f) else Color.White.copy(alpha = 0.075f),
        border = BorderStroke(1.dp, glassBorder()),
        content = content,
    )
}

/** True when the active palette is the light lavender theme. */
@Composable
fun isLightTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

/** Translucent panel fill that stays visible on both palettes. */
@Composable
fun glassFill(darkAlpha: Float = 0.08f): Color =
    if (isLightTheme()) Color.White.copy(alpha = 0.68f) else Color.White.copy(alpha = darkAlpha)

/** Hairline border for glass surfaces. */
@Composable
fun glassBorder(): Color =
    if (isLightTheme()) Color(0x1F241329) else Color.White.copy(alpha = 0.10f)

/**
 * Darkens pastel accents when they are used as text on the light palette so
 * labels stay readable without changing the dark-theme look.
 */
@Composable
fun readableAccent(color: Color): Color =
    if (isLightTheme() && color.luminance() > 0.42f) {
        Color(
            red = color.red * 0.55f,
            green = color.green * 0.50f,
            blue = color.blue * 0.62f,
            alpha = 1f,
        )
    } else {
        color
    }

@Composable
fun VivianTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "ย้อนกลับ",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        if (leading != null) {
            Box(Modifier.padding(start = if (onBack == null) 6.dp else 0.dp, end = 10.dp)) {
                leading()
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

@Composable
fun StatusDot(active: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(if (active) Mint else Lavender.copy(alpha = 0.55f))
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        letterSpacing = 1.2.sp,
    )
}

@Composable
fun Tag(text: String, color: Color = Orchid, textColor: Color? = null) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = textColor ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun GradientDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent)
                )
            )
    )
}

@Composable
fun EmptyHint(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VivianOrb(64.dp)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

val AccentBorder = BorderStroke(1.dp, Lavender.copy(alpha = 0.24f))
val SoftPlum = Plum
