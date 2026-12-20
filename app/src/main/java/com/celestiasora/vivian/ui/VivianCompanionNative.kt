package com.celestiasora.vivian.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.data.ThemeMode

/**
 * Non-camera Companion stage. The host provides an actual native model renderer or local still
 * and the camera callback navigates to the preserved original full-screen camera flow.
 * Neither camera capture nor a web renderer belongs in this composable.
 */
@Composable
fun VivianCompanionNative(
    vm: VivianViewModel,
    state: AppState,
    onOpenMenu: () -> Unit,
    onSendFromCompanion: () -> Unit,
    scene: ImageBitmap?,
    modelStill: ImageBitmap?,
    modifier: Modifier = Modifier,
    onOpenCamera: (() -> Unit)? = null,
    onCall: (() -> Unit)? = null,
    modelLayer: (@Composable (Modifier) -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val dark = state.themeMode == ThemeMode.DARK || (state.themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    val colors = CompanionColors(dark)
    var photoPending by remember { mutableStateOf(false) }
    var micDenied by remember { mutableStateOf(false) }
    val canEdit = !state.loadingMessages && !state.recording && !state.transcribing
    val canAct by rememberUpdatedState(canEdit && !state.sending && !photoPending)
    val ready = state.input.isNotBlank() || state.attachment != null
    val recording by rememberUpdatedState(state.recording)
    fun tap() = haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    fun send() { if (canAct && ready) { tap(); onSendFromCompanion() } }

    DisposableEffect(vm) { onDispose { if (recording) vm.cancelRecording() } }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && canAct) {
            photoPending = true
            vm.attachImage(uri) { photoPending = false }
        }
    }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micDenied = !granted
        if (granted && canAct) vm.startRecording(autoSendAtTimeout = false)
    }

    CompanionCanvas(
        modifier = modifier,
        colors = colors,
        scene = scene,
        modelStill = modelStill,
        modelLayer = modelLayer,
        header = {
            CompanionHeader(colors, { tap(); onOpenMenu() },
                camera = onOpenCamera?.let { action -> { tap(); action() } },
                call = onCall?.let { action -> { tap(); action() } },
            )
        },
        dock = { compact ->
            val latest = state.messages.lastOrNull { it.role == "assistant" }?.takeUnless { it.pending || it.failed }
            val speech = when {
                state.sending -> tr("chat.thinking")
                state.loadingMessages -> null
                else -> latest?.text?.trim()?.takeIf { it.isNotEmpty() }
            }
            val pending = state.sending
            if (speech != null && !compact) key(latest?.id, pending) {
                val motion = android.animation.ValueAnimator.areAnimatorsEnabled()
                var visible by remember { mutableStateOf(!motion) }
                LaunchedEffect(motion) { visible = true }
                val opacity by animateFloatAsState(if (visible) 1f else 0f, tween(220), label = "companion-subtitle")
                Surface(Modifier.graphicsLayer { alpha = opacity }, shape = RoundedCornerShape(17.dp),
                    color = colors.glass, contentColor = colors.text) {
                    val scroll = rememberScrollState()
                    Text(speech, Modifier.fillMaxWidth().heightIn(max = 108.dp).verticalScroll(scroll)
                        .padding(horizontal = 15.dp, vertical = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                        style = TextStyle(fontSize = 15.sp, lineHeight = 23.sp), textAlign = TextAlign.Center)
                }
            }
            val notice = state.errorBanner ?: if (micDenied) tr("chat.micPermission") else null
            if (notice != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.glass, contentColor = colors.text) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(notice, Modifier.weight(1f).padding(start = 13.dp, end = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp, maxLines = 3,
                            overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { tap(); micDenied = false; vm.clearError() }) {
                            CompanionIcon(CompanionGlyph.Close, localCompanion("Dismiss error", "ปิดข้อความแจ้งเตือน", "エラーを閉じる", "오류 닫기", "关闭错误"))
                        }
                    }
                }
            }
            state.attachment?.let {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.glass, contentColor = colors.text) {
                    Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(it.preview, tr("chat.imageWord"), Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)), contentScale = ContentScale.Crop)
                        Text(tr("chat.attached"), Modifier.weight(1f).padding(horizontal = 9.dp), fontSize = 13.sp)
                        IconButton(onClick = { tap(); vm.clearAttachment() }, enabled = !state.sending && !photoPending) {
                            CompanionIcon(CompanionGlyph.Close, localCompanion("Remove photo", "เอารูปออก", "写真を削除", "사진 삭제", "移除照片"))
                        }
                    }
                }
            }
            if (photoPending || state.recording || state.transcribing) {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.glass, contentColor = colors.text) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (!state.recording) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.text)
                        val status = when {
                            state.transcribing -> tr("chat.transcribing")
                            state.recording -> trFormat("chat.listening", "%02d:%02d".format(state.recordSeconds / 60, state.recordSeconds % 60))
                            else -> localCompanion("Preparing photo…", "กำลังเตรียมรูป…", "画像を準備中…", "사진 준비 중…", "正在准备照片…")
                        }
                        Text(status, Modifier.semantics { if (!state.recording) liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp)
                    }
                }
            }
            CompanionComposer(
                value = state.input, onValueChange = vm::updateInput, colors = colors,
                editable = canEdit, busy = !canAct, recording = state.recording,
                showSend = ready, onSend = ::send,
                onPhoto = {
                    tap()
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onMic = {
                    tap()
                    if (state.recording) vm.stopRecording(autoSend = false)
                    else if (canAct) {
                        micDenied = false
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            vm.startRecording(autoSendAtTimeout = false)
                        } else microphone.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
            )
        },
    )
}

internal class CompanionColors(dark: Boolean) {
    val backdrop = if (dark) Color(0xFF19191B) else Color(0xFFFFF6FA)
    val horizon = if (dark) Color(0xFF343039) else Color(0xFFECE1E7)
    val glass = if (dark) Color(0xE6262629) else Color(0xF2FFFBFD)
    val text = if (dark) Color(0xFFFFF5FB) else Color(0xFF291823)
    val muted = if (dark) Color(0xFFC8B8C2) else Color(0xFF6A5463)
    val stroke = if (dark) Color.White.copy(alpha = .20f) else Color(0xFF473141).copy(alpha = .18f)
    val action = if (dark) Color(0xFFF5C4DC) else Color(0xFFA33567)
    val onAction = if (dark) Color(0xFF311A28) else Color.White
}

@Composable
private fun CompanionCanvas(
    modifier: Modifier,
    colors: CompanionColors,
    scene: ImageBitmap?,
    modelStill: ImageBitmap?,
    modelLayer: (@Composable (Modifier) -> Unit)?,
    header: @Composable () -> Unit,
    dock: @Composable (compact: Boolean) -> Unit,
) {
    Box( modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.horizon, colors.backdrop)))) {
        if (scene != null) Image(scene, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            val compact = maxHeight < 410.dp
            if (!compact) {
                val slot = Modifier.align(Alignment.Center).padding(top = 62.dp, bottom = 112.dp)
                    .widthIn(max = 440.dp).fillMaxWidth(.86f).fillMaxHeight()
                when {
                    modelLayer != null -> modelLayer(slot)
                    modelStill != null -> Image(modelStill,
                        localCompanion("Character preview", "พรีวิวตัวละคร", "キャラクタープレビュー", "캐릭터 미리보기", "角色预览"),
                        slot, contentScale = ContentScale.Fit)
                }
            }
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) { header() }
            Column(
                Modifier.align(Alignment.BottomCenter).widthIn(max = 680.dp).fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { dock(compact) }
        }
    }
}

@Composable
private fun CompanionHeader(colors: CompanionColors, menu: () -> Unit, camera: (() -> Unit)?, call: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        CompanionRound(colors, CompanionGlyph.Menu, tr("chat.mainMenu"), menu)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (camera != null) CompanionRound(colors, CompanionGlyph.Camera, tr("chat.camera"), camera)
            if (call != null) CompanionRound(colors, CompanionGlyph.Phone,
                localCompanion("Call Vivian", "โทรหา Vivian", "Vivianに電話", "Vivian에게 전화", "致电 Vivian"), call)
        }
    }
}

@Composable
private fun CompanionRound(colors: CompanionColors, icon: CompanionGlyph, label: String, action: () -> Unit) {
    Surface(shape = CircleShape, color = colors.glass, contentColor = colors.text) {
        IconButton(action, modifier = Modifier.size(48.dp).border(1.dp, colors.stroke, CircleShape)) {
            CompanionIcon(icon, label)
        }
    }
}

@Composable
internal fun CompanionComposer(
    value: String,
    onValueChange: (String) -> Unit,
    colors: CompanionColors,
    editable: Boolean,
    busy: Boolean,
    recording: Boolean,
    showSend: Boolean,
    onSend: () -> Unit,
    onPhoto: (() -> Unit)?,
    onMic: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(28.dp)
    Surface(shape = shape, color = colors.glass, contentColor = colors.text) {
        Row(Modifier.fillMaxWidth().height(52.dp).border(1.dp, colors.stroke, shape).padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (onPhoto != null) IconButton(onPhoto, enabled = !busy, modifier = Modifier.size(48.dp)) {
                CompanionIcon(CompanionGlyph.Plus, tr("chat.attachImage"), if (busy) colors.muted else colors.text)
            }
            BasicTextField(
                value, onValueChange, Modifier.weight(1f).onFocusChanged { focused = it.isFocused },
                enabled = editable, singleLine = true, textStyle = TextStyle(fontSize = 16.sp, color = colors.text),
                cursorBrush = SolidColor(colors.action), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (showSend && !busy) onSend() }),
                decorationBox = { field ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        field()
                        if (value.isEmpty()) Text(tr("chat.composerPh"),
                            Modifier.align(if (focused) Alignment.CenterStart else Alignment.Center),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = colors.muted, fontSize = 15.sp)
                    }
                },
            )
            IconButton(onMic, enabled = !busy || recording, modifier = Modifier.size(48.dp)) {
                CompanionIcon(if (recording) CompanionGlyph.Stop else CompanionGlyph.Mic,
                    tr(if (recording) "chat.stop" else "chat.mic"), if (busy && !recording) colors.muted else colors.text)
            }
            if (showSend) IconButton(onSend, enabled = !busy, modifier = Modifier.size(48.dp)) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(if (busy) colors.stroke else colors.action),
                    contentAlignment = Alignment.Center) {
                    CompanionIcon(CompanionGlyph.Up, tr("chat.send"), if (busy) colors.text else colors.onAction)
                }
            }
        }
    }
}

@Composable
internal fun localCompanion(en: String, th: String, ja: String, ko: String, zh: String) = when (LocalUiLang.current) {
    UiLang.EN -> en; UiLang.TH -> th; UiLang.JA -> ja; UiLang.KO -> ko; UiLang.ZH -> zh
}

private enum class CompanionGlyph(val path: String) {
    Menu("M4 6h16 M4 12h16 M4 18h16"), Plus("M5 12h14 M12 5v14"),
    Close("m18 6-12 12 M6 6l12 12"), Up("m5 12 7-7 7 7 M12 19V5"),
    Stop("M5 5h14v14H5z"),
    Camera("M16 10.4 22 7v10l-6-3.4 M4 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z"),
    Mic("M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z M19 10v2a7 7 0 0 1-14 0v-2 M12 19v3"),
    Phone("M22 16.92v3a2 2 0 0 1-2.18 2 19.8 19.8 0 0 1-17.7-17.74A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72c.12.96.36 1.9.7 2.81a2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45c.91.34 1.85.58 2.81.7A2 2 0 0 1 22 16.92z"),
}

@Composable
private fun CompanionIcon(icon: CompanionGlyph, label: String, color: Color = LocalContentColor.current) {
    val path = remember(icon) { PathParser().parsePathString(icon.path).toPath() }
    Canvas(Modifier.size(22.dp).semantics { contentDescription = label }) {
        val factor = size.width / 24f
        scale(factor, factor, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun FreshCompanionA55Preview() {
    val colors = CompanionColors(dark = true)
    CompanionCanvas(Modifier, colors, null, null, null,
        header = { CompanionHeader(colors, {}, {}, null) },
        dock = { CompanionComposer("Test draft", {}, colors, true, false, false, true, {}, {}, {}) },
    )
}
