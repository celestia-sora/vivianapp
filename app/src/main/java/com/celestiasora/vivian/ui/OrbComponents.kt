package com.celestiasora.vivian.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.ui.theme.SystemSans
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.cos
import kotlin.math.sin

enum class H { Light, Medium, Success, Error, Soft }

@Composable
fun rememberH(): (H) -> Unit {
    val hf = LocalHapticFeedback.current
    val context = LocalContext.current
    return remember(hf, context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        { t: H ->
            try {
                hf.performHapticFeedback(
                    when (t) {
                        H.Light, H.Soft -> HapticFeedbackType.TextHandleMove
                        H.Medium -> HapticFeedbackType.LongPress
                        H.Success -> HapticFeedbackType.Confirm
                        H.Error -> HapticFeedbackType.Reject
                    }
                )
            } catch (_: Throwable) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vibrator != null && vibrator.hasVibrator()) {
                    val effect = when (t) {
                        H.Light, H.Soft -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                        H.Medium -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                        H.Success, H.Error -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    }
                    vibrator.vibrate(effect)
                }
            }
        }
    }
}

enum class OrbState { Idle, Listening, Thinking, Speaking }

private val C1 = Color(0xFFFFC6E9)   // ชมพูหวาน
private val C2 = Color(0xFFEBB1FF)   // ม่วงอ่อน
private val C3 = Color(0xFFD1F2FF)   // ฟ้าใส
private val C4 = Color(0xFFFFE0E0)   // ชมพูนม
private val C5 = Color(0xFFDADAFF)   // ม่วงลาเวนเดอร์

@Composable
fun Orb(
    state: OrbState,
    level: Float,
    modifier: Modifier = Modifier,
    size: Dp = 82.dp,
    onDoublePress: () -> Unit = {},
    onStartDictation: () -> Unit = {},
    onStopDictation: () -> Unit = {},
    onCancelDictation: () -> Unit = {},
) {
    val currentOnDoublePress by rememberUpdatedState(onDoublePress)
    val currentOnStartDictation by rememberUpdatedState(onStartDictation)
    val currentOnStopDictation by rememberUpdatedState(onStopDictation)
    val currentOnCancelDictation by rememberUpdatedState(onCancelDictation)

    var isPressed by remember { mutableStateOf(false) }

    val t = rememberInfiniteTransition(label = "orb")

    val breathe by t.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1900, easing = EaseInOut), RepeatMode.Reverse),
        label = "breathe"
    )
    // Blob orbit angle — faster when Thinking
    val thinkingSpeed = if (state == OrbState.Thinking) 1100 else 4600
    val angle by t.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(thinkingSpeed, easing = LinearEasing)),
        label = "angle"
    )
    val shimmer by t.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = EaseInOut), RepeatMode.Reverse),
        label = "shimmer"
    )

    // Base scale ตาม state:
    // ตอนพูด (Speaking) หรือ Idle ให้อยู่เฉยๆ หายใจปกติ (breathe) — ไม่ขยายขึ้นลงตามเสียงพูด
    // ขยายตามเสียงเฉพาะตอน Listening (คนพูดเข้าไมค์)
    val scale = when (state) {
        OrbState.Idle, OrbState.Speaking -> breathe
        OrbState.Listening               -> 1f + level.coerceIn(0f, 1f) * 0.40f
        OrbState.Thinking                -> 1.02f
    }

    // Effect ย่อตัวเด้งนุ่มๆ ตอนกดนิ้วลงบน Orb
    val pressScaleTarget = if (isPressed) 0.88f else 1f
    val pressScale by animateFloatAsState(
        targetValue = pressScaleTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "pressSc"
    )

    val animScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sc"
    )

    val finalScaleX = animScale * pressScale
    val finalScaleY = animScale * pressScale

    val glowAlpha = when (state) {
        OrbState.Idle, OrbState.Speaking -> 0.55f * shimmer
        OrbState.Listening               -> (0.8f + level.coerceIn(0f, 1f) * 0.25f).coerceIn(0f, 1f)
        OrbState.Thinking                -> 0.9f * shimmer
    }

    // travel radius สำหรับ blob orbit (ใช้ใน Canvas)
    val travel = size * 0.22f

    Box(
        modifier = modifier
            .size(size * 2.4f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    // Wait for first finger down
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true

                    // Wait up to longPress timeout to see if they release early
                    val releasedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        waitForUpOrCancellation()
                    }

                    if (releasedEarly == null) {
                        // ── PRESS AND HOLD → DICTATION ──
                        down.consume()
                        currentOnStartDictation()

                        // Wait for finger release, consuming all move events along the way
                        var released = false
                        while (!released) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            released = event.changes.all { !it.pressed }
                        }
                        isPressed = false
                        currentOnStopDictation()

                    } else {
                        isPressed = false
                        if (!releasedEarly.isConsumed) {
                            // ── CHECK FOR DOUBLE PRESS ──
                            val secondDown = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                                awaitFirstDown(requireUnconsumed = false)
                            }
                            if (secondDown != null) {
                                isPressed = true
                                val secondUp = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                    waitForUpOrCancellation()
                                }
                                isPressed = false
                                if (secondUp != null && !secondUp.isConsumed) {
                                    currentOnDoublePress()
                                }
                            }
                            // Single press → do nothing
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // ── Soft outer glow halo ──
        Canvas(
            modifier = Modifier
                .size(size * 2.2f)
                .graphicsLayer {
                    scaleX = finalScaleX
                    scaleY = finalScaleY
                }
        ) {
            val r = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to C1.copy(alpha = 0.45f * glowAlpha),
                    0.35f to C2.copy(alpha = 0.30f * glowAlpha),
                    0.65f to C3.copy(alpha = 0.18f * glowAlpha),
                    1f to Color.Transparent,
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }

        // ── Orb core: native BlurMaskFilter blobs (no square artifacts) ──
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = finalScaleX
                    scaleY = finalScaleY
                }
                .shadow(
                    elevation = if (state == OrbState.Listening) (14 + level * 20).dp else 6.dp,
                    shape = CircleShape,
                    spotColor = C1,
                    ambientColor = C2
                )
                .clip(CircleShape)
        ) {
            val w = size.toPx()
            val cx = w / 2f
            val cy = w / 2f
            val r = w / 2f
            val t = w * 0.22f   // travel radius

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas

                fun blobPaint(color: Color, blurR: Float, alpha: Int) =
                    android.graphics.Paint().apply {
                        isAntiAlias = true
                        this.color = android.graphics.Color.argb(
                            alpha,
                            (color.red * 255).toInt(),
                            (color.green * 255).toInt(),
                            (color.blue * 255).toInt()
                        )
                        maskFilter = android.graphics.BlurMaskFilter(
                            blurR, android.graphics.BlurMaskFilter.Blur.NORMAL
                        )
                    }

                // 5 blobs หมุน orbit — ใช้ BlurMaskFilter จริง ไม่มี square
                nc.drawCircle(cx + cos(angle) * t,                        cy + sin(angle) * t,                        r * 0.72f, blobPaint(C1, r * 0.48f, 220))
                nc.drawCircle(cx + cos(angle + 1.257f) * t,               cy + sin(angle + 1.257f) * t,               r * 0.68f, blobPaint(C2, r * 0.45f, 210))
                nc.drawCircle(cx + cos(angle + 2.513f) * t,               cy + sin(angle + 2.513f) * t,               r * 0.65f, blobPaint(C3, r * 0.42f, 200))
                nc.drawCircle(cx + cos(angle + 3.770f) * t,               cy + sin(angle + 3.770f) * t,               r * 0.62f, blobPaint(C4, r * 0.40f, 195))
                nc.drawCircle(cx + cos(angle + 5.027f) * t * 0.75f,       cy + sin(angle + 5.027f) * t * 0.75f,       r * 0.60f, blobPaint(C5, r * 0.38f, 190))

                // Central white luminous flare
                nc.drawCircle(cx, cy, r * 0.38f,
                    android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.argb(160, 255, 255, 255)
                        maskFilter = android.graphics.BlurMaskFilter(r * 0.28f, android.graphics.BlurMaskFilter.Blur.NORMAL)
                    }
                )

                // Specular highlight (top-left)
                nc.drawCircle(cx * 0.65f, cy * 0.55f, r * 0.28f,
                    android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.argb(130, 255, 255, 255)
                        maskFilter = android.graphics.BlurMaskFilter(r * 0.18f, android.graphics.BlurMaskFilter.Blur.NORMAL)
                    }
                )
            }

            // Glass rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        C3.copy(alpha = 0.4f),
                        Color.White.copy(alpha = 0.05f),
                        C1.copy(alpha = 0.4f)
                    )
                ),
                radius = r - 1f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
            )
        }
    }
}

@Composable
fun Subtitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(spring(0.55f, 600f), initialScale = 0.9f) +
                slideInVertically { it / 4 }) togetherWith
            (fadeOut(tween(150)) + slideOutVertically { -it / 6 })
        },
        label = "sub",
        modifier = modifier
    ) { s ->
        Text(
            text = s,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontFamily = SystemSans,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            maxLines = 5,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                shadow = Shadow(
                    color = Color.Black.copy(0.85f),
                    offset = Offset(0f, 2f),
                    blurRadius = 10f
                )
            ),
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}
