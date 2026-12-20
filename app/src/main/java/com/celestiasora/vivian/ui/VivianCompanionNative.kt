package com.celestiasora.vivian.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.data.ThemeMode

internal val CompanionFrameRadius = 27.dp

@Composable
internal fun VivianCompanionNative(
    state: AppState,
    actions: CompanionActions,
    onOpenMenu: () -> Unit,
    scene: ImageBitmap?,
    modelStill: ImageBitmap?,
    modifier: Modifier = Modifier,
    onCall: (() -> Unit)? = null,
    modelLayer: (@Composable (Modifier) -> Unit)? = null,
    cameraLayer: (@Composable (Modifier) -> Unit)? = null,
    cameraOpening: Boolean = false,
    liveReady: Boolean = false,
    liveBusy: Boolean = false,
    liveNotice: String? = null,
    dismissLiveNotice: () -> Unit = {},
    onToggleCamera: () -> Unit,
    onLiveFrame: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val dark = state.themeMode == ThemeMode.DARK || (state.themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    val colors = CompanionColors(dark)
    val live = cameraLayer != null
    val attachments = rememberCompanionAttachments(actions)
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var attachmentAnchor by remember { mutableStateOf<Rect?>(null) }
    var launchAfterRetract by remember { mutableStateOf<(() -> Unit)?>(null) }
    var micDenied by remember { mutableStateOf(false) }
    val canEdit = !state.loadingMessages && !state.recording && !state.transcribing &&
        !attachments.pending && !liveBusy
    val canAct by rememberUpdatedState(canEdit && !state.sending)
    val ready = state.input.isNotBlank() || state.attachment != null
    val lastRecording by rememberUpdatedState(state.recording)
    val latestActions by rememberUpdatedState(actions)
    fun send() {
        if (!canAct) return
        if (live && state.attachment == null) {
            if (liveReady) onLiveFrame(true)
        } else if (ready) actions.send()
    }

    fun chooseAttachment(action: () -> Unit) {
        launchAfterRetract = action
        showAttachmentMenu = false
    }

    DisposableEffect(Unit) { onDispose { if (lastRecording) latestActions.cancelRecording() } }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micDenied = !granted
        if (granted && canAct) latestActions.startRecording()
    }

    Box(modifier.fillMaxSize()) {
    CompanionCanvas(
        modifier = Modifier.fillMaxSize(), colors = colors, scene = scene, modelStill = modelStill,
        modelLayer = modelLayer, cameraLayer = cameraLayer,
        header = {
            CompanionHeader(
                colors, onOpenMenu, live,
                cameraEnabled = !cameraOpening && (live || (!state.recording && !state.transcribing)),
                camera = onToggleCamera, call = onCall,
            )
        },
        overlay = { compact ->
            val latest = state.messages.lastOrNull { it.role == "assistant" }?.takeUnless { it.pending || it.failed }
            val speech = when {
                state.sending -> tr("chat.thinking")
                state.loadingMessages -> null
                else -> latest?.text?.let(::displayChatReply)?.takeIf { it.isNotBlank() }
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (speech != null && !compact) key(latest?.id, state.sending) {
                    val motion = android.animation.ValueAnimator.areAnimatorsEnabled()
                    var visible by remember { mutableStateOf(!motion) }
                    LaunchedEffect(motion) { visible = true }
                    val opacity by animateFloatAsState(if (visible) 1f else 0f, tween(220), label = "companion-subtitle")
                    Surface(Modifier.graphicsLayer { alpha = opacity }, shape = RoundedCornerShape(17.dp),
                        color = colors.glass, contentColor = colors.text) {
                        Text(speech, Modifier.fillMaxWidth().heightIn(max = 82.dp).verticalScroll(rememberScrollState())
                            .padding(horizontal = 15.dp, vertical = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                            style = TextStyle(fontSize = 15.sp, lineHeight = 23.sp), textAlign = TextAlign.Center)
                    }
                }
                if (live && !compact && state.attachment == null && liveNotice == null) {
                    val hint = if (!liveReady) localCompanion(
                        "Opening camera…", "กำลังเปิดกล้อง…", "カメラを起動中…", "카메라 여는 중…", "正在打开相机…",
                    ) else localCompanion(
                        "Send includes the current camera frame.", "กดส่งเพื่อแนบภาพจากกล้องตอนนี้",
                        "送信すると今の映像を写真で添付します。", "보내면 현재 카메라 화면이 첨부돼요.", "发送时会附上当前画面。",
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.glass, contentColor = colors.text) {
                        Text(hint, Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp)
                    }
                }
            }
        },
        dock = {
            val notice = liveNotice ?: attachments.notice ?: state.errorBanner ?: if (micDenied) tr("chat.micPermission") else null
            if (notice != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.glass, contentColor = colors.text) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(notice, Modifier.weight(1f).padding(start = 13.dp, end = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp, maxLines = 3,
                            overflow = TextOverflow.Ellipsis)
                        VivianGrowthButton(action = {
                            when {
                                liveNotice != null -> dismissLiveNotice()
                                attachments.notice != null -> attachments.clearNotice()
                                state.errorBanner != null -> actions.clearError()
                                else -> micDenied = false
                            }
                        }) {
                            CompanionIcon(CompanionGlyph.Close, localCompanion("Dismiss notice", "ปิดข้อความ", "閉じる", "닫기", "关闭"))
                        }
                    }
                }
            }
            state.attachment?.let {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.glass, contentColor = colors.text) {
                    Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(it.preview, tr("chat.imageWord"), Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)), contentScale = ContentScale.Crop)
                        Text(tr("chat.attached"), Modifier.weight(1f).padding(horizontal = 9.dp), fontSize = 13.sp)
                        VivianGrowthButton(action = actions.clearAttachment, enabled = !state.sending && !attachments.pending && !liveBusy) {
                            CompanionIcon(CompanionGlyph.Close, localCompanion("Remove photo", "เอารูปออก", "写真を外す", "사진 삭제", "移除照片"))
                        }
                    }
                }
            }
            val busyStatus = attachments.pending || liveBusy || state.recording || state.transcribing
            if (busyStatus) {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.glass, contentColor = colors.text) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        if (!state.recording) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.text)
                        }
                        val status = when {
                            state.transcribing -> tr("chat.transcribing")
                            state.recording -> trFormat("chat.listening", "%02d:%02d".format(state.recordSeconds / 60, state.recordSeconds % 60))
                            else -> localCompanion("Preparing attachment…", "กำลังเตรียมไฟล์แนบ…", "添付を準備中…", "첨부 준비 중…", "正在准备附件…")
                        }
                        Text(status, Modifier.semantics { if (!state.recording) liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp)
                    }
                }
            }
            CompanionComposer(
                value = state.input, onValueChange = actions.input, colors = colors,
                editable = canEdit, busy = !canAct, recording = state.recording,
                showSend = live || ready, sendEnabled = !live || state.attachment != null || liveReady,
                onSend = ::send,
                onImeSend = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    send()
                },
                onAttach = { if (attachmentAnchor != null) showAttachmentMenu = true },
                attachEnabled = launchAfterRetract == null,
                onAttachAnchor = { attachmentAnchor = it },
                onMic = if (!actions.micEnabled) null else ({
                    if (state.recording) {
                        if (live && state.attachment == null) {
                            val conversationId = actions.current().conversationId
                            actions.stopRecording {
                                if (latestActions.current().conversationId == conversationId) onLiveFrame(true)
                            }
                        } else actions.stopRecordingToDraft()
                    } else if (canAct) {
                        micDenied = false
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            actions.startRecording()
                        } else microphone.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }),
            )
        },
    )
    CompanionAttachmentMenu(
        open = showAttachmentMenu,
        anchor = attachmentAnchor,
        modifier = Modifier.matchParentSize().statusBarsPadding().imePadding(),
        colors = colors, dismiss = { showAttachmentMenu = false },
        takePhotoEnabled = canAct && (!live || liveReady),
        onClosed = {
            val launch = launchAfterRetract
            launchAfterRetract = null
            if (launch != null && canAct) {
                keyboard?.hide()
                focusManager.clearFocus()
                launch()
            }
        },
        onDocument = { chooseAttachment(attachments.document) },
        onCamera = { chooseAttachment { if (live) onLiveFrame(false) else attachments.camera() } },
        onGallery = { chooseAttachment(attachments.gallery) },
    )
    }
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
    cameraLayer: (@Composable (Modifier) -> Unit)?,
    header: @Composable () -> Unit,
    overlay: @Composable (compact: Boolean) -> Unit,
    dock: @Composable (compact: Boolean) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(colors.backdrop).statusBarsPadding().imePadding()) {
        val compact = maxHeight < 410.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.widthIn(max = 960.dp).fillMaxWidth().padding(horizontal = 16.dp)
                .padding(top = if (compact) 2.dp else 10.dp, bottom = if (compact) 4.dp else 10.dp)
                .testTag("vivian-companion-header")) { header() }
            val shape = RoundedCornerShape(CompanionFrameRadius)
            Box(
                Modifier.widthIn(max = 960.dp).fillMaxWidth().weight(1f)
                    .clip(shape).background(Brush.verticalGradient(listOf(colors.horizon, colors.backdrop)))
                    .border(1.dp, colors.stroke.copy(alpha = .1f), shape).testTag("vivian-companion-frame"),
            ) {
                // Compose scene and CameraX in the same measured slot; the model doesn't remount.
                Box(Modifier.matchParentSize()) {
                    if (cameraLayer != null) cameraLayer(Modifier.matchParentSize())
                    else if (scene != null) Image(scene, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
                Box(Modifier.align(Alignment.Center).widthIn(max = 480.dp).fillMaxWidth(.9f).fillMaxHeight(.94f)) {
                    when {
                        modelLayer != null -> modelLayer(Modifier.matchParentSize())
                        modelStill != null -> Image(modelStill,
                            localCompanion("Character preview", "ตัวอย่างตัวละคร", "キャラクターのプレビュー", "캐릭터 미리보기", "角色预览"),
                            Modifier.matchParentSize(), contentScale = ContentScale.Fit)
                    }
                }
                Box(Modifier.align(Alignment.BottomCenter).widthIn(max = 680.dp).fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) { overlay(compact) }
            }
            Column(
                Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 16.dp)
                    .padding(top = if (compact) 6.dp else 14.dp, bottom = if (compact) 4.dp else 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { dock(compact) }
        }
    }
}

@Composable
private fun CompanionHeader(
    colors: CompanionColors, menu: () -> Unit, live: Boolean, cameraEnabled: Boolean, camera: () -> Unit, call: (() -> Unit)?,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        CompanionRound(colors, CompanionGlyph.Menu, tr("chat.mainMenu"), menu)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            val close = localCompanion("Close live camera", "ปิดกล้องไลฟ์", "ライブカメラを閉じる", "라이브 카메라 닫기", "关闭实时相机")
            CompanionRound(
                colors, if (live) CompanionGlyph.Close else CompanionGlyph.Camera,
                if (live) close else tr("chat.camera"), camera, enabled = cameraEnabled,
                modifier = Modifier.testTag(if (live) "vivian-camera-close" else "vivian-camera-open"),
            )
            if (call != null) CompanionRound(colors, CompanionGlyph.Phone,
                localCompanion("Call Vivian", "โทรหา Vivian", "Vivianに電話", "Vivian에게 전화", "呼叫 Vivian"), call)
        }
    }
}

@Composable
private fun CompanionRound(
    colors: CompanionColors, icon: CompanionGlyph, label: String, action: () -> Unit,
    enabled: Boolean = true, modifier: Modifier = Modifier,
) {
    VivianGrowthButton(action, modifier, enabled) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(colors.glass).border(1.dp, colors.stroke, CircleShape),
            contentAlignment = Alignment.Center) {
            CompanionIcon(icon, label, if (enabled) colors.text else colors.muted)
        }
    }
}

@Composable
private fun CompanionAttachmentMenu(
    open: Boolean, anchor: Rect?, modifier: Modifier, colors: CompanionColors,
    dismiss: () -> Unit, onClosed: () -> Unit, takePhotoEnabled: Boolean,
    onDocument: () -> Unit, onCamera: () -> Unit, onGallery: () -> Unit,
) {
    val title = localCompanion("Add to chat", "เพิ่มในแชต", "チャットに追加", "채팅에 추가", "添加到聊天")
    VivianSourceMenu(
        open, anchor, title, colors.glass, colors.stroke, 272.dp, modifier,
        onDismiss = dismiss, onClosed = onClosed,
    ) { active ->
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp)
            .testTag("vivian-companion-attachment-sheet")) {
            Row(Modifier.fillMaxWidth().padding(start = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                VivianGrowthButton(dismiss, enabled = active) {
                    CompanionIcon(CompanionGlyph.Close, localCompanion("Close attachment menu", "ปิดเมนูไฟล์แนบ",
                        "添付メニューを閉じる", "첨부 메뉴 닫기", "关闭附件菜单"), colors.muted)
                }
            }
            CompanionAttachmentChoice(colors, CompanionGlyph.File, "vivian-attach-file",
                localCompanion("Attach file", "แนบไฟล์", "ファイルを添付", "파일 첨부", "附加文件"), active, onDocument)
            CompanionAttachmentChoice(colors, CompanionGlyph.PhotoCamera, "vivian-take-photo",
                localCompanion("Take photo", "ถ่ายรูป", "写真を撮る", "사진 찍기", "拍照"), active && takePhotoEnabled, onCamera)
            CompanionAttachmentChoice(colors, CompanionGlyph.Picture, "vivian-choose-image",
                localCompanion("Choose image", "เลือกรูป", "画像を選択", "이미지 선택", "选择图片"), active, onGallery)
        }
    }
}

@Composable
private fun CompanionAttachmentChoice(
    colors: CompanionColors, glyph: CompanionGlyph, tag: String, label: String, enabled: Boolean, action: () -> Unit,
) {
    VivianGrowthAction(action, Modifier.fillMaxWidth().testTag(tag), enabled) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            CompanionIcon(glyph, null, if (enabled) colors.action else colors.muted)
            Text(label, color = if (enabled) colors.text else colors.muted, fontSize = 16.sp)
        }
    }
}

@Composable
private fun CompanionComposer(
    value: String,
    onValueChange: (String) -> Unit,
    colors: CompanionColors,
    editable: Boolean,
    busy: Boolean,
    recording: Boolean,
    showSend: Boolean,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    onMic: (() -> Unit)?,
    sendEnabled: Boolean = true,
    onImeSend: () -> Unit = onSend,
    onAttachAnchor: ((Rect) -> Unit)? = null,
    attachEnabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(28.dp)
    Surface(Modifier.testTag("vivian-companion-composer"), shape = shape, color = colors.glass, contentColor = colors.text) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).border(1.dp, colors.stroke, shape).padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically) {
            VivianGrowthButton(onAttach, Modifier.testTag("vivian-companion-attach"), !busy && attachEnabled, onAttachAnchor) {
                CompanionIcon(CompanionGlyph.Plus, localCompanion("Add attachment", "เพิ่มไฟล์แนบ", "添付を追加", "첨부 추가", "添加附件"),
                    if (busy) colors.muted else colors.text)
            }
            BasicTextField(
                value, onValueChange, Modifier.weight(1f).padding(vertical = 8.dp).onFocusChanged { focused = it.isFocused },
                enabled = editable, maxLines = 3, textStyle = TextStyle(fontSize = 16.sp, color = colors.text),
                cursorBrush = SolidColor(colors.action), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (showSend && !busy && sendEnabled) onImeSend() }),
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
            VivianGrowthButton(onMic ?: {}, enabled = onMic != null && (!busy || recording)) {
                CompanionIcon(if (recording) CompanionGlyph.Stop else CompanionGlyph.Mic,
                    tr(if (recording) "chat.stop" else "chat.mic"), if (onMic == null || (busy && !recording)) colors.muted else colors.text)
            }
            if (showSend) VivianGrowthButton(onSend, enabled = !busy && sendEnabled) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(if (busy || !sendEnabled) colors.stroke else colors.action),
                    contentAlignment = Alignment.Center) {
                    CompanionIcon(CompanionGlyph.Up, tr("chat.send"), if (busy || !sendEnabled) colors.text else colors.onAction)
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
    File("M6 3h8l5 5v13H6z M14 3v5h5 M9 13h7 M9 17h7"),
    PhotoCamera("M4 7h4l2-3h4l2 3h4a1 1 0 0 1 1 1v11a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V8a1 1 0 0 1 1-1z M16 13a4 4 0 1 1-8 0 4 4 0 0 1 8 0z"),
    Picture("M4 4h16v16H4z M4 17l5-5 4 4 3-3 4 4 M15 8h.1"),
    Camera("M16 10.4 22 7v10l-6-3.4 M4 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2z"),
    Mic("M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z M19 10v2a7 7 0 0 1-14 0v-2 M12 19v3"),
    Phone("M22 16.92v3a2 2 0 0 1-2.18 2 19.8 19.8 0 0 1-17.7-17.74A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72c.12.96.36 1.9.7 2.81a2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45c.91.34 1.85.58 2.81.7A2 2 0 0 1 22 16.92z"),
}

@Composable
private fun CompanionIcon(icon: CompanionGlyph, label: String?, color: Color = LocalContentColor.current) {
    val path = remember(icon) { PathParser().parsePathString(icon.path).toPath() }
    Canvas(Modifier.size(22.dp).then(if (label == null) Modifier else Modifier.semantics { contentDescription = label })) {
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
    CompanionCanvas(Modifier, colors, null, null, null, null,
        header = { CompanionHeader(colors, {}, false, true, {}, null) }, overlay = {},
        dock = { CompanionComposer("Test draft", {}, colors, true, false, false, true, {}, {}, {}) },
    )
}
