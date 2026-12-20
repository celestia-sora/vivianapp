package com.celestiasora.vivian.ui

import android.Manifest
import android.animation.ValueAnimator
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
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
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import kotlin.math.abs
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

private data class SendFlight(val id: String, val conversationId: String, val from: Rect)
private class ChatBounds { var composer: Rect? = null; var root = Offset.Zero }

internal data class ChatBubblePlacement(val full: Rect, val visible: Rect)
internal data class ChatSendGeometry(val target: Rect, val launch: Offset, val startScale: Float)

private fun Rect.validFlightBounds() = left.isFinite() && top.isFinite() && right.isFinite() &&
    bottom.isFinite() && width.isFinite() && height.isFinite() && width > 0f && height > 0f

internal fun freezeChatSendGeometry(origin: Rect, placement: ChatBubblePlacement, root: Offset): ChatSendGeometry? {
    val full = placement.full
    val visible = placement.visible
    if (!origin.validFlightBounds() || !full.validFlightBounds() || !visible.validFlightBounds() ||
        !root.x.isFinite() || !root.y.isFinite()
    ) return null
    if (abs(full.left - visible.left) > .5f || abs(full.top - visible.top) > .5f ||
        abs(full.right - visible.right) > .5f || abs(full.bottom - visible.bottom) > .5f
    ) return null
    val target = full.translate(Offset(-root.x, -root.y))
    val launch = Offset(origin.right - full.right, origin.center.y - full.center.y)
    if (!target.validFlightBounds() || !launch.x.isFinite() || !launch.y.isFinite()) return null
    val startScale = minOf(origin.width / full.width, origin.height / full.height).coerceIn(.83f, .96f)
    return ChatSendGeometry(target, launch, startScale)
}

private const val SendPlacementWaitMillis = 96L

/** Native chat only. Companion owns the camera and its existing full-screen presentation. */
@Composable
fun NativeTextChat(
    vm: VivianViewModel,
    state: AppState,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onCall: (() -> Unit)? = null,
    drawerSwipeEnabled: Boolean = true,
) = NativeChatContent(
    state, onOpenMenu,
    NativeChatActions(vm::updateInput, vm::sendChat, vm::attachImage,
        { vm.startRecording(autoSendAtTimeout = false) }, { vm.stopRecording(autoSend = false) },
        vm::cancelRecording, vm::clearAttachment, vm::retryLastFromChat, vm::clearError),
    modifier, onCall, drawerSwipeEnabled,
)

internal data class NativeChatActions(
    val input: (String) -> Unit,
    val send: () -> String?,
    val attach: (android.net.Uri, (Boolean) -> Unit) -> Unit,
    val startRecording: () -> Unit,
    val stopRecording: () -> Unit,
    val cancelRecording: () -> Unit,
    val clearAttachment: () -> Unit,
    val retry: () -> Unit,
    val clearError: () -> Unit,
)

@Composable
internal fun NativeChatContent(
    state: AppState, onOpenMenu: () -> Unit, actions: NativeChatActions,
    modifier: Modifier = Modifier, onCall: (() -> Unit)? = null,
    drawerSwipeEnabled: Boolean = true,
) {
    val tones = nativeChatTones(state.themeMode)
    val context = LocalContext.current
    val listState = androidx.compose.runtime.key(state.conversationId) { rememberLazyListState() }
    val bounds = remember { ChatBounds() }
    val photos = remember(state.token) { mutableStateMapOf<String, ImageBitmap>() }
    var flight by remember { mutableStateOf<SendFlight?>(null) }
    val haptic = LocalHapticFeedback.current
    val motion = ValueAnimator.areAnimatorsEnabled()
    fun feedback() = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    var fieldFocused by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var micError by remember { mutableStateOf(false) }
    val canUseInput = !state.loadingMessages && !state.recording && !state.transcribing
    val canSend = canUseInput && !state.sending && !preparing && (state.input.isNotBlank() || state.attachment != null)
    fun send() {
        if (!canSend) return
        val photo = state.attachment?.preview
        val origin = bounds.composer
        val id = actions.send() ?: return
        feedback()
        if (photo != null) {
            if (photos.size >= 8) photos.keys.firstOrNull()?.let { photos.remove(it) }
            photos[id] = photo
        }
        flight = if (ValueAnimator.areAnimatorsEnabled() && origin?.validFlightBounds() == true) {
            SendFlight(id, state.conversationId, origin)
        } else null
        listState.requestScrollToItem(0)
    }
    val wasRecording by rememberUpdatedState(state.recording)
    val currentCancel by rememberUpdatedState(actions.cancelRecording)
    DisposableEffect(Unit) {
        onDispose { if (wasRecording) currentCancel() }
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            preparing = true
            actions.attach(uri) { preparing = false }
        }
    }
    val currentCanStartMic by rememberUpdatedState(canUseInput && !preparing)
    val requestMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        micError = !allowed
        if (allowed && currentCanStartMic) actions.startRecording()
    }

    val flightId = flight?.id
    val progress = remember(flightId) { Animatable(0f) }
    var measured by remember(flightId) { mutableStateOf<ChatBubblePlacement?>(null) }
    var frozen by remember(flightId) { mutableStateOf<Pair<ChatBubblePlacement, ChatSendGeometry>?>(null) }
    val targetMessage = flight?.takeIf {
        (it.conversationId.isBlank() || it.conversationId == state.conversationId) && !state.loadingMessages
    }?.let { active -> state.messages.firstOrNull { it.id == active.id && it.role == "user" && !it.pending } }
    val currentCanFly by rememberUpdatedState(targetMessage != null)
    val currentList by rememberUpdatedState(listState)
    val visibleFlight = frozen?.takeIf {
        motion && targetMessage != null && measured == it.first && !listState.isScrollInProgress
    }?.second

    LaunchedEffect(flightId, motion) {
        val active = flight ?: return@LaunchedEffect
        try {
            if (!motion) return@LaunchedEffect
            // Real messages are visible throughout measurement. A late, clipped or moving target
            // skips the optional animation rather than delaying the outgoing message.
            val placement = withTimeoutOrNull(SendPlacementWaitMillis) {
                snapshotFlow { measured }.filterNotNull().first()
            } ?: return@LaunchedEffect
            val root = bounds.root
            val geometry = freezeChatSendGeometry(active.from, placement, root) ?: return@LaunchedEffect
            withFrameNanos { }
            if (flight?.id != active.id || !currentCanFly || currentList.isScrollInProgress ||
                measured != placement || bounds.root != root
            ) return@LaunchedEffect
            frozen = placement to geometry
            progress.animateTo(1f, tween(295, easing = BubbleArrival))
        } finally {
            if (flight?.id == active.id) flight = null
        }
    }
    LaunchedEffect(flightId, frozen, visibleFlight) {
        // Once interrupted, never re-show the animation if a row scrolls back into position.
        if (frozen != null && visibleFlight == null && flight?.id == flightId) flight = null
    }

    Box(modifier.fillMaxSize().onGloballyPositioned { bounds.root = it.positionInRoot() }) {
    Column(
        Modifier.fillMaxSize().background(tones.background).statusBarsPadding().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 14.dp)) {
            ChatHeaderAction(
                action = { feedback(); onOpenMenu() },
                tones = tones,
                modifier = Modifier.align(Alignment.CenterStart),
            ) { ChatGlyph(Glyph.Menu, tr("chat.mainMenu"), size = 23.dp) }

            Column(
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
        // The message viewport owns this gesture; the header and composer keep their own inputs.
        Box(contentWidth.weight(1f).chatDrawerSwipe(drawerSwipeEnabled) { feedback(); onOpenMenu() }) {
            when {
                state.loadingMessages && state.messages.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center).size(24.dp), color = tones.action, strokeWidth = 2.dp)
                state.messages.isEmpty() -> ChatGreeting(Modifier.align(Alignment.Center), tones, motion)
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.messages.asReversed(), key = { it.id }) { message ->
                        val track = message.id == targetMessage?.id
                        NativeChatBubble(
                            message, tones, motion, photos[message.id], hidePixels = track && visibleFlight != null,
                            onPlacement = if (track) { placement -> measured = placement } else null,
                        )
                    }
                }
            }
        }
        Column(contentWidth.padding(start = 14.dp, end = 14.dp, bottom = 6.dp)) {
            // Keep the keyboard/composer siblings stable when a retry row appears or disappears.
            Box(Modifier.fillMaxWidth()) {
                val message = state.errorBanner ?: if (micError) tr("chat.micPermission") else null
                if (message != null) {
                    Row(
                        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(message, Modifier.weight(1f), color = tones.error, style = MaterialTheme.typography.bodySmall)
                        Box {
                            if (state.lastFailedText != null) {
                                Box(
                                    Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp).clip(CircleShape)
                                        .clickable(enabled = !state.sending, onClick = { feedback(); actions.retry() })
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(uiText("Retry", "ลองอีกครั้ง", "再試行", "다시 시도", "重试"), color = tones.action)
                                }
                            }
                        }
                        IconButton(onClick = { micError = false; actions.clearError() }) {
                            ChatGlyph(Glyph.Close, uiText("Dismiss error", "ปิดข้อความผิดพลาด", "エラーを閉じる", "오류 닫기", "关闭错误"), tint = tones.muted)
                        }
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
                    IconButton(onClick = { feedback(); actions.clearAttachment() }, enabled = !preparing) {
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
                Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(shape).background(tones.surface).border(1.dp, tones.border, shape).padding(horizontal = 3.dp),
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
                    onValueChange = actions.input,
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp).onFocusChanged { fieldFocused = it.isFocused }
                        .onGloballyPositioned { bounds.composer = it.boundsInRoot() },
                    enabled = !state.loadingMessages && !state.recording && !state.transcribing,
                    maxLines = 4,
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
                    IconButton(onClick = { feedback(); actions.stopRecording() }, modifier = Modifier.size(44.dp)) {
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
                                actions.startRecording()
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

    if (visibleFlight != null && targetMessage != null) {
        val photo = photos[targetMessage.id]
        ChatSendFlight(visibleFlight, progress, outgoingChatText(targetMessage, photo), photo, tones)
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
private val BubbleArrival = CubicBezierEasing(0.20f, 0.82f, 0.27f, 1.04f)

@Composable
private fun outgoingChatText(message: ChatMessage, photo: ImageBitmap?): String =
    if (photo != null && message.text == tr("chat.imageSent")) "" else message.text

@Composable
private fun ChatSendFlight(
    geometry: ChatSendGeometry,
    progress: Animatable<Float, *>,
    text: String,
    photo: ImageBitmap?,
    tones: ChatTones,
) {
    val density = LocalDensity.current
    val target = geometry.target
    val offset = IntOffset(target.left.roundToInt(), target.top.roundToInt())
    val width = with(density) { target.width.toDp() }
    val height = with(density) { target.height.toDp() }
    ChatBubbleBody(
        text, photo, true, tones,
        Modifier.offset { offset }.size(width, height)
            .graphicsLayer {
                // Layout and wrapping are frozen at the real bubble's exact size. Only the
                // graphics layer moves, so an image or multi-line caption never reflows in flight.
                val remaining = 1f - progress.value
                val scale = 1f + (geometry.startScale - 1f) * remaining
                transformOrigin = TransformOrigin(1f, .5f)
                scaleX = scale
                scaleY = scale
                translationX = target.left - offset.x + geometry.launch.x * remaining
                translationY = target.top - offset.y + geometry.launch.y * remaining
            }
            .testTag("vivian-chat-flight")
            .clearAndSetSemantics { hideFromAccessibility() },
        decorative = true,
    )
}

@Composable
private fun NativeChatBubble(
    message: ChatMessage, tones: ChatTones, motion: Boolean, photo: ImageBitmap?, hidePixels: Boolean,
    onPlacement: ((ChatBubblePlacement?) -> Unit)?,
) {
    val outgoing = message.role == "user"
    val text = if (outgoing) outgoingChatText(message, photo) else displayChatReply(message.text)
    if (!message.pending && !outgoing && text.isBlank()) return
    val placementModifier = if (onPlacement != null) {
        val report by rememberUpdatedState(onPlacement)
        DisposableEffect(message.id) { onDispose { report(null) } }
        Modifier.onGloballyPositioned {
            val full = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat()))
            report(ChatBubblePlacement(full, it.boundsInRoot()))
        }.drawWithContent {
            // Keep the real row's accessibility node intact even while the decorative layer flies.
            if (!hidePixels) drawContent()
        }
    } else Modifier
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start) {
        if (message.pending) {
            ChatThinking(Modifier.clip(RoundedCornerShape(22.dp)).background(tones.incoming), tones.muted, motion)
        } else {
            ChatBubbleBody(text, photo, outgoing, tones, Modifier.testTag("vivian-chat-message-${message.id}")
                .fillMaxWidth(.86f).wrapContentWidth(if (outgoing) Alignment.End else Alignment.Start)
                .then(placementModifier))
        }
    }
}

private val voiceTag = Regex("""(?i)\[(?:playful|slightly flustered|annoyed|sighs|chuckles|laughs|whispers|gentle|soft|excited|sad|happy)\]""")
private val unfinishedVoiceTag = Regex("""(?im)^\[(?:slight|playful|annoy|sigh|chuckl|laugh|whisper|gentl|excit|happy)[a-z ]*$""")

internal fun displayChatReply(raw: String): String = raw.replace(voiceTag, "").replace(unfinishedVoiceTag, "").trim()

@Composable
private fun ChatBubbleBody(
    text: String, photo: ImageBitmap?, outgoing: Boolean, tones: ChatTones, modifier: Modifier,
    decorative: Boolean = false,
) {
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).background(if (outgoing) tones.outgoing else tones.incoming)
            .padding(horizontal = if (photo == null) 15.dp else 6.dp, vertical = if (photo == null) 10.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (photo != null) Image(
            bitmap = photo, contentDescription = if (decorative) null else tr("chat.imageWord"), contentScale = ContentScale.Fit,
            modifier = Modifier.size(width = 224.dp, height = 152.dp).clip(RoundedCornerShape(16.dp)),
        )
        if (text.isNotBlank()) Text(text, Modifier.padding(horizontal = if (photo == null) 0.dp else 9.dp),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
            color = if (outgoing) tones.onOutgoing else tones.text,
        )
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
