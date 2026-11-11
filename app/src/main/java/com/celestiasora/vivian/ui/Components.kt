package com.celestiasora.vivian.ui

import android.graphics.Matrix
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import com.valentinerutto.orbmotion.orbs.AnimatedThinkingOrb
import com.valentinerutto.orbmotion.orbs.OrbState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.AccentDeep
import com.celestiasora.vivian.ui.theme.Blush
import com.celestiasora.vivian.ui.theme.BorderInk
import com.celestiasora.vivian.ui.theme.BorderInkSoft
import com.celestiasora.vivian.ui.theme.CardTint
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkMuted
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.Itim
import com.celestiasora.vivian.ui.theme.Mint
import com.celestiasora.vivian.ui.theme.SystemSans
import com.celestiasora.vivian.ui.theme.WebBg
import com.celestiasora.vivian.ui.theme.WebBgDeep
import com.celestiasora.vivian.ui.theme.WebBgGlow
import com.celestiasora.vivian.ui.theme.WebBgMid
import com.celestiasora.vivian.ui.theme.WebBgSoft
import kotlin.math.max

// ---------------------------------------------------------------- surfaces

/**
 * `radial-gradient(ellipse RX RY at CX CY, ...)` as a Compose brush: the shader
 * is built in a unit space and stretched, which is the only way to get a true
 * ellipse out of Compose's circular radial gradient.
 */
private class EllipseGradient(
    private val colors: List<Color>,
    private val stops: List<Float>,
    private val cx: Float,
    private val cy: Float,
    private val rx: Float,
    private val ry: Float,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val centerX = cx * size.width
        val centerY = cy * size.height
        val radiusX = max(rx * size.width, 1f)
        val radiusY = max(ry * size.height, 1f)
        val gradient = android.graphics.RadialGradient(
            0f,
            0f,
            1f,
            colors.map { it.toArgb() }.toIntArray(),
            stops.toFloatArray(),
            android.graphics.Shader.TileMode.CLAMP,
        )
        gradient.setLocalMatrix(
            Matrix().apply {
                postScale(radiusX, radiusY)
                postTranslate(centerX, centerY)
            }
        )
        return gradient
    }
}

/** The live stage gradient (`companion-stage.vivian-bg`, phone breakpoint). */
fun stageBrush(): Brush = EllipseGradient(
    colors = listOf(WebBgSoft, WebBg, WebBgMid, WebBgDeep),
    stops = listOf(0f, 0.34f, 0.68f, 1f),
    cx = 0.5f,
    cy = 0.36f,
    rx = 0.95f,
    ry = 0.54f,
)

/** The private entrance gradient (`login-shell`). */
fun loginBrush(): Brush = EllipseGradient(
    colors = listOf(WebBgGlow, WebBg, WebBgMid, WebBgMid),
    stops = listOf(0f, 0.45f, 0.80f, 1f),
    cx = 0.5f,
    cy = 0.38f,
    rx = 0.95f,
    ry = 0.74f,
)

/** `login-shell` radial plus its aurora and star dust. */
@Composable
fun LoginBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(loginBrush())) {
        AuroraBlobs()
        StarDust()
    }
}

@Composable
private fun AuroraBlobs() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x30B98AD6), Color.Transparent),
                center = Offset(size.width * 0.42f, size.height * 0.42f),
                radius = size.minDimension * 0.72f,
            ),
            radius = size.minDimension * 0.72f,
            center = Offset(size.width * 0.42f, size.height * 0.42f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x26A78BFA), Color.Transparent),
                center = Offset(size.width * 0.65f, size.height * 0.60f),
                radius = size.minDimension * 0.60f,
            ),
            radius = size.minDimension * 0.60f,
            center = Offset(size.width * 0.65f, size.height * 0.60f),
        )
    }
}

/** The masked 94px dot grid behind the login card. */
@Composable
private fun StarDust() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 94.dp.toPx()
        val dot = 1.dp.toPx()
        var y = step / 2
        while (y < size.height) {
            val t = y / size.height
            // mask-image: linear-gradient(transparent, #0008 45%, transparent)
            val fade = if (t < 0.45f) t / 0.45f else ((1f - t) / 0.55f).coerceAtLeast(0f)
            var x = step / 2
            while (x < size.width) {
                drawCircle(
                    color = Color(0xFF8A6FB5).copy(alpha = 0.5f * fade),
                    radius = dot,
                    center = Offset(x, y),
                )
                x += step
            }
            y += step
        }
    }
}

@Composable
fun StageBackground(
    scene: androidx.compose.ui.graphics.ImageBitmap?,
    modifier: Modifier = Modifier,
    showScene: Boolean = true,
) {
    Box(modifier.fillMaxSize().background(stageBrush())) {
        if (showScene && scene != null) {
            Image(
                bitmap = scene,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** A full-bleed stage that keeps the gradient visible under a soft scene photo. */
@Composable
fun StageGradient(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(stageBrush()))
}

// -------------------------------------------------------------------- orb

/**
 * Expressive animated thinking orb powered by OrbMotion (valentineRutto/OrbMotionKMPLibrary).
 * Adapts its internal motion state according to AI activity:
 * Listening, Searching/Thinking, Composing/Speaking, or Breathing/Weaving.
 */
@Composable
fun SiriOrb(
    size: Dp,
    modifier: Modifier = Modifier,
    speaking: Boolean = false,
    thinking: Boolean = false,
    recording: Boolean = false,
    color: Color = Color.Unspecified,
) {
    val orbState = when {
        recording -> OrbState.LISTENING
        thinking -> OrbState.SEARCHING
        speaking -> OrbState.COMPOSING
        else -> OrbState.WEAVING
    }
    AnimatedThinkingOrb(
        modifier = modifier.size(size),
        state = orbState,
        size = size.value,
        speed = if (thinking || speaking || recording) 1.25f else 0.85f,
        color = if (color != Color.Unspecified) color else AccentDeep,
    )
}

/** Soft orb used by smaller surfaces. */
@Composable
fun VivianOrb(
    size: Dp,
    speaking: Boolean = false,
    thinking: Boolean = false,
    recording: Boolean = false,
    modifier: Modifier = Modifier,
) {
    SiriOrb(
        size = size,
        speaking = speaking,
        thinking = thinking,
        recording = recording,
        modifier = modifier,
    )
}

/** Big stage presence that stands in for the Live2D canvas with OrbMotion. */
@Composable
fun StagePresence(
    modifier: Modifier = Modifier,
    speaking: Boolean = false,
    thinking: Boolean = false,
    recording: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "presence")
    val float by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4_500, easing = LinearEasing), RepeatMode.Reverse),
        label = "presence-float",
    )
    val orbState = when {
        recording -> OrbState.LISTENING
        thinking -> OrbState.SOLVING
        speaking -> OrbState.COMPOSING
        else -> OrbState.BREATHING
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .padding(bottom = (float * 10).dp)
                .size(240.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x55B98AD6),
                            Color(0x18B98AD6),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = this.size.minDimension / 2f,
                    ),
                    radius = this.size.minDimension / 2f,
                )
            }
            AnimatedThinkingOrb(
                modifier = Modifier.size(180.dp),
                state = orbState,
                size = 180f,
                speed = if (thinking || speaking || recording) 1.25f else 0.85f,
                color = AccentDeep,
            )
        }
    }
}

// ------------------------------------------------------------------ chrome

@Composable
fun CircleControl(
    size: Dp = 40.dp,
    active: Boolean = false,
    recording: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val fill = when {
        recording -> Color(0x8CE88AA0)
        active -> Color(0xCCE0D6FF)
        else -> Color(0x66FFFFFF)
    }
    Box(
        modifier = Modifier
            .size(size)
            .shadow(3.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, BorderInkSoft, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** `.brand-mark`: a rotated blob outline with an open right edge. */
@Composable
fun BrandMark(size: Dp = 34.dp, color: Color = Ink) {
    Canvas(Modifier.size(size).rotate(-37f)) {
        val stroke = 2.5.dp.toPx()
        val inset = stroke / 2f
        val w = this.size.width - inset * 2
        val h = this.size.height - inset * 2
        // border-radius: 87% 12% 87% 12%
        val big = CornerRadius(w * 0.435f, h * 0.435f)
        val small = CornerRadius(w * 0.06f, h * 0.06f)
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(Offset(inset, inset), Size(w, h)),
                    topLeft = big,
                    topRight = small,
                    bottomRight = big,
                    bottomLeft = small,
                )
            )
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                0f to color,
                0.62f to color,
                0.97f to color.copy(alpha = 0f),
                1f to color.copy(alpha = 0f),
            ),
            style = Stroke(width = stroke),
        )
    }
}

/** Crescent inside the login constellation. */
@Composable
fun CrescentMoon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * 0.42f
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        val outer = Path().apply {
            addOval(Rect(Offset(c.x - r, c.y - r), Size(r * 2, r * 2)))
        }
        val cut = Path().apply {
            addOval(Rect(Offset(c.x - r * 0.55f, c.y - r * 1.18f), Size(r * 1.75f, r * 1.75f)))
        }
        val moon = Path().apply { op(outer, cut, PathOperation.Difference) }
        drawPath(
            path = moon,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF9C86C4), Color(0xFF7C6AA8)),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r),
            ),
        )
    }
}

@Composable
fun VivianTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("back"),
                        tint = Ink,
                    )
                }
            }
            if (leading != null) {
                Box(Modifier.padding(start = if (onBack == null) 8.dp else 0.dp, end = 10.dp)) {
                    leading()
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = "VIVIAN / ${title.uppercase()}",
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = InkMuted,
                    ),
                )
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.57).sp,
                        color = Ink,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing()
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderInkSoft))
    }
}

@Composable
fun PanelHeader(
    eyebrow: String,
    title: String,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Column(Modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .statusBarsPadding()
            .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("back"),
                    tint = Ink,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
        } else {
            // `.menu-window .floating-panel-head > div { margin-left: 42px }`
            Spacer(Modifier.width(44.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = eyebrow.uppercase(),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = Color(0xFF7C6AA8),
                ),
            )
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.57).sp,
                    color = Ink,
                ),
            )
        }
        if (onClose != null) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0x14241329))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = tr("close"),
                    tint = Ink,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        trailing()
    }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderInkSoft))
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1EBF0)),
        shadowElevation = 2.dp,
        content = content,
    )
}

/** True when the active palette is the light lavender theme (always, on the web). */
@Composable
fun isLightTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() > 0.5f

/** Translucent panel/card fill from the web glass recipe. */
@Composable
fun glassFill(@Suppress("UNUSED_PARAMETER") darkAlpha: Float = 0.08f): Color =
    Color(0x80FFFFFF)

/** Hairline border for glass surfaces. */
@Composable
fun glassBorder(): Color = BorderInk

@Composable
fun readableAccent(color: Color): Color = color

@Composable
fun StatusDot(active: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(if (active) Mint else Accent.copy(alpha = 0.55f))
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.padding(horizontal = 2.dp, vertical = 8.dp),
        style = TextStyle(
            fontFamily = SystemSans,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = InkMuted,
        ),
    )
}

@Composable
fun Tag(text: String, color: Color = CardTint, textColor: Color? = null) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = textColor ?: color),
        )
    }
}

@Composable
fun GradientDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BorderInkSoft)
    )
}

@Composable
fun EmptyHint(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp, horizontal = 12.dp),
        style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, lineHeight = 18.sp, color = InkSoft),
        textAlign = TextAlign.Center,
    )
}

// ------------------------------------------------------------------ inputs

@Composable
fun WebTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minHeight: Dp = 44.dp,
    chrome: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = singleLine,
        textStyle = TextStyle(
            fontFamily = SystemSans,
            fontSize = 16.sp,
            color = Ink,
        ),
        cursorBrush = SolidColor(AccentDeep),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (singleLine) Modifier.heightIn(min = minHeight) else Modifier.heightIn(min = minHeight))
                    .then(
                        if (chrome) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xA6FFFFFF))
                                .border(1.dp, Color(0x30241329), RoundedCornerShape(12.dp))
                                .padding(horizontal = 13.dp, vertical = if (singleLine) 0.dp else 10.dp)
                        } else {
                            Modifier.padding(horizontal = 4.dp)
                        }
                    ),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = TextStyle(fontFamily = SystemSans, fontSize = 15.sp, color = Color(0xA65F5470)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
                if (trailing != null) trailing()
            }
        },
    )
}

/** `.floating-option`: full-width glass row with a trailing strong value. */
@Composable
fun WebOption(
    label: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    leading: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x73FFFFFF))
            .border(1.dp, Color(0x26241329), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(9.dp))
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = Ink),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = InkMuted,
                ),
            )
        }
    }
}

@Composable
fun WebButton(
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) Ink else Color(0x8CFFFFFF))
            .border(
                1.dp,
                if (primary) Color.Transparent else Color(0x33241329),
                RoundedCornerShape(14.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = SystemSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (primary) Color(0xFFF2ECF7) else Ink,
            ),
        )
    }
}

val AccentBorder = BorderStroke(1.dp, BorderInkSoft)
val SoftPlum = Ink

/** Accessible 44dp hit area wrapper used around the orb controls. */
@Composable
fun TapTarget(content: @Composable () -> Unit) {
    Box(contentAlignment = Alignment.Center) { content() }
}
