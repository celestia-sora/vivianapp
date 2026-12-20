package com.celestiasora.vivian.ui

import android.Manifest
import android.animation.ValueAnimator
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.R
import com.celestiasora.vivian.data.ChatMessage
import com.celestiasora.vivian.data.ThemeMode
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private data class ChatTones(
    val background: Color,
    val surface: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val incoming: Color,
    val outgoing: Color,
    val onOutgoing: Color,
    val action: Color,
    val onAction: Color,
    val error: Color,
)

@Composable
private fun nativeChatTones(mode: ThemeMode): ChatTones {
    val dark = mode == ThemeMode.DARK || (mode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    return if (dark) {
        ChatTones(
            Color(0xFF19191B), Color(0xFF262629), Color(0xFF434046),
            Color(0xFFF8F2F6), Color(0xFFC5BAC3), Color(0xFF303034),
            Color(0xFFF4C9DF), Color(0xFF2B1622), Color(0xFFF5C4DC), Color(0xFF2B1622), Color(0xFFFFB7CC),
        )
    } else {
        ChatTones(
            Color(0xFFFFF6FA), Color(0xFFFFFBFD), Color(0xFFE6D8E0),
            Color(0xFF281824), Color(0xFF695464), Color(0xFFFBEDF4),
            Color(0xFFF8D3E5), Color(0xFF321926), Color(0xFFA33567), Color.White, Color(0xFF9E2851),
        )
    }
}

@Composable
private fun uiText(en: String, th: String, ja: String, ko: String, zh: String): String = when (LocalUiLang.current) {
    UiLang.EN -> en
    UiLang.TH -> th
    UiLang.JA -> ja
    UiLang.KO -> ko
    UiLang.ZH -> zh
}

/** Native chat only. Companion owns the camera and its existing full-screen presentation. */
@Composable
fun NativeTextChat(
    vm: VivianViewModel,
    state: AppState,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onCall: (() -> Unit)? = null,
) {
    val tones = nativeChatTones(state.themeMode)
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val motion = ValueAnimator.areAnimatorsEnabled()
    fun feedback() = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    var fieldFocused by remember { mutableStateOf(false) }
    var turn by remember { mutableStateOf<Pair<String?, String>?>(null) }
    val entered = remember { mutableSetOf<String>() }
    var preparing by remember { mutableStateOf(false) }
    var micError by remember { mutableStateOf(false) }
    var followedConversation by remember { mutableStateOf<String?>(null) }
    var followedUserMessage by remember { mutableStateOf<String?>(null) }
    val canUseInput = !state.sending && !state.loadingMessages && !state.recording && !state.transcribing
    val canSend = canUseInput && !preparing && (state.input.isNotBlank() || state.attachment != null)
    fun send() {
        if (canSend) {
            feedback()
            vm.send()
        }
    }
    val wasRecording by rememberUpdatedState(state.recording)
    DisposableEffect(vm) {
        onDispose { if (wasRecording) vm.cancelRecording() }
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            preparing = true
            vm.attachImage(uri) { preparing = false }
        }
    }
    val currentCanStartMic by rememberUpdatedState(canUseInput && !preparing)
    val requestMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        micError = !allowed
        if (allowed && currentCanStartMic) vm.startRecording(autoSendAtTimeout = false)
    }

    LaunchedEffect(state.conversationId, state.messages.size, state.messages.lastOrNull()?.pending) {
        if (state.messages.isEmpty()) {
            turn = null
            entered.clear()
            followedConversation = state.conversationId
            followedUserMessage = null
            return@LaunchedEffect
        }
        val layout = listState.layoutInfo
        val atTail = (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= layout.totalItemsCount - 3
        val latestUser = state.messages.lastOrNull { it.role == "user" }?.id
        val changedConversation = followedConversation != state.conversationId
        val justSent = state.sending && latestUser != null && latestUser != followedUserMessage
        if (changedConversation || justSent) {
            entered.clear()
            turn = if (justSent) latestUser to state.messages.last().id else null
        }
        followedConversation = state.conversationId
        followedUserMessage = latestUser
        if (atTail || changedConversation || justSent) listState.scrollToItem(state.messages.lastIndex)
    }

    Column(
        modifier.fillMaxSize().background(tones.background).statusBarsPadding().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 14.dp)) {
            ChatHeaderAction(
                action = { feedback(); onOpenMenu() },
                tones = tones,
                modifier = Modifier.align(Alignment.CenterStart),
            ) { ChatGlyph(Glyph.Menu, tr("chat.mainMenu"), size = 23.dp) }

            if (state.messages.isNotEmpty()) Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.vivian_chat_avatar),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Text("Vivian", style = MaterialTheme.typography.titleSmall, fontSize = 14.sp, color = tones.text, fontWeight = FontWeight.SemiBold)
            }

            if (onCall != null) {
                ChatHeaderAction(
                    action = { feedback(); onCall() },
                    tones = tones,
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    ChatGlyph(if (state.messages.isEmpty()) Glyph.AudioLines else Glyph.Phone,
                        uiText("Call Vivian", "โทรหา Vivian", "Vivianに電話", "Vivian에게 전화", "致电 Vivian"),
                    )
                }
            }
        }

        val contentWidth = Modifier.widthIn(max = 760.dp).fillMaxWidth()
        Box(contentWidth.weight(1f)) {
            when {
                state.loadingMessages && state.messages.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center).size(24.dp), color = tones.action, strokeWidth = 2.dp)
                state.messages.isEmpty() -> ChatGreeting(Modifier.align(Alignment.Center), tones, motion)
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    items(state.messages, key = { it.id }) { message ->
                        val isFresh = message.id == turn?.first || message.id == turn?.second
                        NativeChatBubble(message, tones, motion, isFresh, entered)
                    }
                }
            }
        }

        Column(contentWidth.padding(start = 14.dp, end = 14.dp, bottom = 6.dp)) {
            val message = state.errorBanner ?: if (micError) tr("chat.micPermission") else null
            if (message != null) {
                Row(
                    Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(message, Modifier.weight(1f), color = tones.error, style = MaterialTheme.typography.bodySmall)
                    if (state.lastFailedText != null) {
                        TextButton(onClick = { feedback(); vm.retryLast() }, enabled = !state.sending) {
                            Text(uiText("Retry", "ลองอีกครั้ง", "再試行", "다시 시도", "重试"), color = tones.action)
                        }
                    }
                    IconButton(onClick = { micError = false; vm.clearError() }) {
                        ChatGlyph(Glyph.Close, uiText("Dismiss error", "ปิดข้อความแจ้งเตือน", "エラーを閉じる", "오류 닫기", "关闭错误"), tint = tones.muted)
                    }
                }
            }

            state.attachment?.let {
                Row(
                    Modifier.padding(bottom = 4.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        bitmap = it.preview, contentDescription = tr("chat.imageWord"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Text(tr("chat.attached"), Modifier.padding(start = 9.dp).weight(1f), color = tones.muted, style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { feedback(); vm.clearAttachment() }, enabled = !preparing) {
                        ChatGlyph(Glyph.Close, uiText("Remove photo", "เอารูปออก", "写真を削除", "사진 제거", "移除照片"), tint = tones.text)
                    }
                }
            }
            if (state.recording || state.transcribing || preparing) {
                Text(
                    when {
                        state.recording -> trFormat("chat.listening", "%02d:%02d".format(state.recordSeconds / 60, state.recordSeconds % 60))
                        state.transcribing -> tr("chat.transcribing")
                        else -> uiText("Preparing photo…", "กำลังเตรียมรูป…", "写真を準備中…", "사진 준비 중…", "正在准备照片…")
                    },
                    Modifier.padding(start = 10.dp, bottom = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    color = tones.muted, style = MaterialTheme.typography.bodySmall,
                )
            }
            val shape = RoundedCornerShape(32.dp)
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(shape).background(tones.surface).border(1.dp, tones.border, shape).padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    enabled = canUseInput && !preparing,
                    modifier = Modifier.size(44.dp),
                    onClick = { feedback(); pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                ) {
                    ChatGlyph(Glyph.Plus, tr("chat.attachImage"), tint = if (canUseInput && !preparing) tones.text else tones.muted)
                }
                BasicTextField(
                    value = state.input,
                    onValueChange = vm::updateInput,
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp).onFocusChanged { fieldFocused = it.isFocused },
                    enabled = !state.loadingMessages && !state.recording && !state.transcribing,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = tones.text),
                    cursorBrush = SolidColor(tones.action),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                    decorationBox = { field ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            field()
                            if (state.input.isEmpty()) {
                                Text(tr("chat.composerPh"), Modifier.align(if (fieldFocused) Alignment.CenterStart else Alignment.Center), color = tones.muted,
                                    style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        }
                    },
                )
                if (state.recording) {
                    IconButton(onClick = { feedback(); vm.stopRecording(autoSend = false) }, modifier = Modifier.size(44.dp)) {
                        ChatGlyph(Glyph.Stop, tr("chat.stop"), tint = tones.error)
                    }
                } else {
                    IconButton(
                        modifier = Modifier.size(44.dp),
                        enabled = canUseInput && !preparing,
                        onClick = {
                            feedback()
                            micError = false
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                vm.startRecording(autoSendAtTimeout = false)
                            } else requestMic.launch(Manifest.permission.RECORD_AUDIO)
                        },
                    ) { ChatGlyph(Glyph.Mic, tr("chat.mic"), tint = if (canUseInput && !preparing) tones.text else tones.muted) }
                }
                if (state.input.isNotBlank() || state.attachment != null) {
                    IconButton(onClick = { send() }, modifier = Modifier.size(48.dp), enabled = canSend) {
                        Surface(Modifier.size(36.dp), CircleShape, color = if (canSend) tones.action else tones.incoming,
                            contentColor = if (canSend) tones.onAction else tones.muted) {
                            Box(contentAlignment = Alignment.Center) {
                                ChatGlyph(Glyph.ArrowUp, tr("chat.send"), size = 20.dp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun ChatHeaderAction(action: () -> Unit, tones: ChatTones, modifier: Modifier, icon: @Composable () -> Unit) {
    Surface(modifier, CircleShape, color = tones.surface, contentColor = tones.text) {
        IconButton(onClick = action, modifier = Modifier.size(48.dp).border(1.dp, tones.border, CircleShape), content = icon)
    }
}

@Composable
private fun ChatGreeting(modifier: Modifier, tones: ChatTones, motion: Boolean) {
    val lang = LocalUiLang.current
    val locale = when (lang) {
        UiLang.EN -> Locale.ENGLISH
        UiLang.TH -> Locale.forLanguageTag("th-TH")
        UiLang.JA -> Locale.JAPANESE
        UiLang.KO -> Locale.KOREAN
        UiLang.ZH -> Locale.SIMPLIFIED_CHINESE
    }
    val day = LocalDate.now().dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    val greeting = uiText("Happy $day", "สุขสันต์$day", "$day、やっほー", "${day}이네요!", "${day}好呀")
    val prompt = uiText("What's on your mind?", "วันนี้มีอะไรอยู่ในใจ?", "今日はどんな気分？", "오늘은 무슨 생각 중이에요?", "今天在想什么？")
    Column(modifier.padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val first = remember { Animatable(if (motion) 0f else 1f) }
        val second = remember { Animatable(if (motion) 0f else 1f) }
        LaunchedEffect(motion) { if (motion) first.animateTo(1f, tween(320, easing = ChatArrival)) else first.snapTo(1f) }
        LaunchedEffect(motion) { if (motion) second.animateTo(1f, tween(320, delayMillis = 46, easing = ChatArrival)) else second.snapTo(1f) }
        Text(greeting, Modifier.graphicsLayer { alpha = first.value; translationY = (1 - first.value) * 9.dp.toPx() },
            style = MaterialTheme.typography.headlineMedium, color = tones.text, textAlign = TextAlign.Center)
        Text(prompt, Modifier.graphicsLayer { alpha = second.value; translationY = (1 - second.value) * 9.dp.toPx() },
            style = MaterialTheme.typography.titleMedium, color = tones.muted, textAlign = TextAlign.Center)
    }
}

private val ChatArrival = CubicBezierEasing(0.18f, 0.82f, 0.24f, 1f)
private val BubbleArrival = CubicBezierEasing(0.18f, 0.84f, 0.28f, 1.08f)

@Composable
private fun NativeChatBubble(message: ChatMessage, tones: ChatTones, motion: Boolean, fresh: Boolean, entered: MutableSet<String>) {
    val outgoing = message.role == "user"
    val eligible = fresh && !message.pending && !message.failed
    val appear = remember(message.id, eligible, motion) { motion && eligible && message.id !in entered }
    val arrival = remember(message.id, appear) { Animatable(if (appear) 0f else 1f) }
    LaunchedEffect(message.id, appear) {
        if (appear) {
            entered.add(message.id)
            arrival.animateTo(1f, tween(340, easing = BubbleArrival))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start) {
        val shape = RoundedCornerShape(22.dp)
        if (message.pending) {
            ChatThinking(Modifier.clip(shape).background(tones.incoming), tones.muted, motion)
        } else {
            Text(
                message.text,
                Modifier.fillMaxWidth(0.86f).wrapContentWidth(if (outgoing) Alignment.End else Alignment.Start)
                    .graphicsLayer {
                        val value = arrival.value
                        alpha = value.coerceIn(0f, 1f)
                        translationX = (1 - value) * (if (outgoing) 8.dp else (-8).dp).toPx()
                        translationY = (1 - value) * 9.dp.toPx()
                    }.clip(shape).background(if (outgoing) tones.outgoing else tones.incoming)
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
                color = if (outgoing) tones.onOutgoing else tones.text,
            )
        }
    }
}

@Composable
private fun ChatThinking(modifier: Modifier, tint: Color, motion: Boolean) {
    val label = tr("chat.thinking")
    var elapsedMs by remember { mutableStateOf(0f) }
    LaunchedEffect(motion) {
        if (!motion) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { elapsedMs = ((it - start) / 1_000_000L % 1040L).toFloat() }
    }
    Box(modifier.padding(horizontal = 15.dp, vertical = 10.dp).semantics {
        contentDescription = label
        liveRegion = LiveRegionMode.Polite
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(32.dp, 18.dp)) {
            for (i in 0..2) {
                val phase = ((elapsedMs - i * 115f + 1040f) % 1040f) / 1040f
                val lift = if (motion && phase < .58f) sin(PI * phase / .58).toFloat() else 0f
                drawCircle(tint.copy(alpha = .65f + lift * .35f), radius = 2.5.dp.toPx(),
                    center = androidx.compose.ui.geometry.Offset((4 + i * 12).dp.toPx(), center.y - lift * 3.dp.toPx()))
            }
        }
    }
}

private enum class Glyph(val svg: String) {
    Menu("M4 6h16 M4 12h16 M4 18h16"),
    Plus("M5 12h14 M12 5v14"),
    Close("m18 6-12 12 M6 6l12 12"),
    ArrowUp("m5 12 7-7 7 7 M12 19V5"),
    Stop("M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z"),
    Mic("M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z M19 10v2a7 7 0 0 1-14 0v-2 M12 19v3"),
    AudioLines("M2 10v3 M6 6v11 M10 3v18 M14 8v7 M18 5v13 M22 10v3"),
    Phone("M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72c.12.96.36 1.9.7 2.81a2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45c.91.34 1.85.58 2.81.7A2 2 0 0 1 22 16.92z"),
}

@Composable
private fun ChatGlyph(glyph: Glyph, label: String, tint: Color = LocalContentColor.current, size: Dp = 22.dp) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.svg).toPath() }
    Canvas(Modifier.size(size).semantics { contentDescription = label }) {
        val factor = this.size.width / 24f
        scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, tint, style = Stroke(width = if (glyph == Glyph.Menu) 2.05f else 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
