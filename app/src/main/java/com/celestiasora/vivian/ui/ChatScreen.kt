package com.celestiasora.vivian.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans
import java.io.File

@Composable
fun ChatScreen(
    state: AppState,
    background: androidx.compose.ui.graphics.ImageBitmap?,
    onMenu: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenConversations: () -> Unit,
    onNewConversation: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttachPhoto: (Uri, (Boolean) -> Unit) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: (((() -> Unit) -> Unit) -> Unit),
    onCancelRecording: () -> Unit,
    onClearAttachment: () -> Unit,
    onStopSpeaking: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val h = rememberH()
    val uiLang = LocalUiLang.current

    var micMessage by remember { mutableStateOf<String?>(null) }
    var textOpen by remember { mutableStateOf(false) }
    var showMiniMenu by remember { mutableStateOf(false) }
    var liveCamera by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var pendingCameraSend by remember { mutableStateOf<(() -> Unit)?>(null) }
    var captureRequest by remember { mutableStateOf<(() -> Unit)?>(null) }
    val inputFocus = remember { FocusRequester() }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { cameraError = null; liveCamera = true }
        else cameraError = "Camera permission is required"
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAttachPhoto(uri) { }
    }
    val requestLiveCamera = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            liveCamera = !liveCamera
        } else cameraPermission.launch(Manifest.permission.CAMERA)
    }
    val sendWithLiveFrame: (() -> Unit) -> Unit = { dispatchSend ->
        if (liveCamera && !state.sending) {
            if (captureRequest == null) {
                cameraError = "กล้องกำลังเปิดอยู่ ลองส่งอีกครั้งเมื่อเห็นภาพพรีวิว"
            } else {
                onClearAttachment()
                pendingCameraSend = dispatchSend
                captureRequest?.invoke()
            }
        } else dispatchSend()
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            micMessage = null
            h(H.Medium)
            onStartRecording()
        } else {
            micMessage = stringFor(uiLang, "chat.micPermission")
            h(H.Error)
        }
    }

    val requestMic = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            h(H.Medium)
            onStartRecording()
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val lastVivian = remember(state.messages) {
        state.messages.lastOrNull { it.role == "assistant" }?.text
    }
    val thinking = state.sending || state.transcribing

    val orbState = when {
        state.recording -> OrbState.Listening
        thinking -> OrbState.Thinking
        state.speaking -> OrbState.Speaking
        else -> OrbState.Idle
    }

    LaunchedEffect(orbState) {
        if (orbState != OrbState.Speaking) {
            h(H.Soft)
        }
    }

    LaunchedEffect(state.speaking) {
        if (state.speaking) {
            h(H.Light)
        }
    }

    LaunchedEffect(state.errorBanner) {
        if (state.errorBanner != null) {
            h(H.Error)
        }
    }

    LaunchedEffect(textOpen) {
        if (textOpen) {
            runCatching { inputFocus.requestFocus() }
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
    }

    val smoothLevel by animateFloatAsState(
        targetValue = state.audioLevel,
        animationSpec = tween(60),
        label = "smoothLevel"
    )

    val overlayOpen = showMiniMenu || textOpen
    val animatedDim by animateFloatAsState(
        targetValue = if (overlayOpen) 0.38f else 0f,
        animationSpec = tween(250),
        label = "animatedDim"
    )
    val stageBlur by animateDpAsState(
        targetValue = if (overlayOpen) 18.dp else 0.dp,
        animationSpec = tween(250),
        label = "stageBlur"
    )

    Box(Modifier.fillMaxSize()) {
        // live camera sits behind the transparent Live2D stage
        if (liveCamera) {
            LiveCameraView(
                modifier = Modifier.fillMaxSize(),
                onCaptureReady = { captureRequest = it },
                onError = { cameraError = it; pendingCameraSend = null },
                onCaptureComplete = { uri ->
                    onAttachPhoto(uri) { prepared ->
                        val dispatch = pendingCameraSend
                        pendingCameraSend = null
                        if (prepared) dispatch?.invoke()
                        else cameraError = "เตรียมภาพจากกล้องไม่สำเร็จ จึงยังไม่ได้ส่งข้อความ"
                    }
                },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (stageBlur > 0.dp) Modifier.blur(stageBlur) else Modifier)
        ) {
            if (!liveCamera) StageBackground(scene = background)

            val stageUrl = remember(state.activeModelId, state.syncedModelPacks) {
                val modelId = state.activeModelId
                if (modelId.isNullOrBlank()) return@remember null
                val packId = modelId.substringBefore(':')
                val manifestPath = modelId.substringAfter(':', missingDelimiterValue = "")
                if (manifestPath.isBlank()) return@remember null
                if (!state.syncedModelPacks.containsKey(packId)) return@remember null
                StageHost.stageUrl(packId, manifestPath)
            }
            if (stageUrl != null) {
                Live2dStage(
                    manifestUrl = stageUrl,
                    expressions = state.activeExpressions,
                    resetKey = state.stageResetKey,
                    mouthLevel = state.ttsAmplitude,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (!liveCamera) {
                StagePresence(
                    modifier = Modifier.padding(bottom = 120.dp),
                    speaking = state.speaking,
                    thinking = thinking,
                    recording = state.recording,
                )
            }
        }

        if (liveCamera) {
            Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
                .clip(CircleShape).background(Color(0xAA17131D)).clickable { liveCamera = false }
                .padding(horizontal = 14.dp, vertical = 9.dp)) {
                Text("×", color = Color.White, fontSize = 22.sp)
            }
            cameraError?.let { msg ->
                Text(msg, Modifier.align(Alignment.TopCenter).padding(top = 60.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color(0xCC17131D)).padding(12.dp), color = Color.White)
            }
        }

        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.35f)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 23.dp, top = 22.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onMenu)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(size = 30.dp, color = Ink)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Vivian",
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = 28.sp,
                    letterSpacing = (-1.96).sp,
                    color = Ink,
                ),
            )
        }

        state.errorBanner?.let { error ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 66.dp, start = 18.dp, end = 18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xEBFFEBF2))
                    .border(1.dp, Color(0x8CD184A0), RoundedCornerShape(999.dp))
                    .clickable {
                        if (state.lastFailedText != null) onRetry() else onDismissError()
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = error,
                    modifier = Modifier.weight(1f, fill = false),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = Color(0xFF5C2A3F)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (state.lastFailedText != null) tr("chat.retryClose") else "×",
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5C2A3F)
                    ),
                )
            }
        }

        // dim scrim placed before bottom column so controls stay interactive
        if (animatedDim > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = animatedDim))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            showMiniMenu = false
                            textOpen = false
                        }
                    )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 4.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val lastUserText = remember(state.messages) {
                state.messages.lastOrNull { it.role == "user" && !it.failed && it.text.isNotBlank() }?.text
            }
            val lastVivianText = remember(state.messages) {
                state.messages.lastOrNull { it.role == "assistant" && !it.pending && it.text.isNotBlank() }?.text
            }

            val subtitleText = when {
                textOpen -> ""
                state.recording -> trFormat("chat.listening", formatSeconds(state.recordSeconds))
                state.transcribing -> tr("chat.transcribing")
                state.sending -> lastUserText?.let { cleanSubtitle(it) } ?: tr("chat.thinking")
                else -> lastVivianText?.let { cleanSubtitle(it) } ?: ""
            }

            if (subtitleText.isNotBlank()) {
                Subtitle(
                    text = subtitleText,
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(horizontal = 16.dp)
                )
            }

            micMessage?.let { message ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xCCFFFFFF))
                        .border(1.dp, Color(0x33241329), RoundedCornerShape(999.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message,
                        style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = Ink),
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { micMessage = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, null, tint = InkSoft, modifier = Modifier.size(13.dp))
                    }
                }
            }

            if (state.attachment != null) {
                val attachment = state.attachment
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xD9FFFFFF))
                        .border(1.dp, Color(0x66B98AD6), RoundedCornerShape(20.dp))
                        .padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.foundation.Image(
                        bitmap = attachment.preview,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0x26241329), RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("chat.attached"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = Ink),
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0D6FF))
                            .clickable(onClick = onClearAttachment),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("×", style = TextStyle(fontSize = 13.sp, color = Ink))
                    }
                }
            }

            AnimatedVisibility(
                visible = showMiniMenu,
                enter = scaleIn(
                    spring(0.72f, 520f),
                    initialScale = 0.82f,
                    transformOrigin = TransformOrigin(0.5f, 1f)
                ) + fadeIn(tween(180)),
                exit = scaleOut(targetScale = 0.88f) + fadeOut(tween(120))
            ) {
                val menuShape = RoundedCornerShape(22.dp)
                Row(
                    modifier = Modifier
                        .shadow(
                            elevation = 18.dp,
                            shape = menuShape,
                            spotColor = Color(0x35000000),
                            ambientColor = Color(0x18000000)
                        )
                        .clip(menuShape)
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color(0xF5FFFFFF),
                                    Color(0xDDF6F2FA)
                                )
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.95f),
                                    Color.White.copy(alpha = 0.35f)
                                )
                            ),
                            shape = menuShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // swallow taps on empty bar space
                        )
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppleGlassButton(
                        icon = Icons.Rounded.Keyboard,
                        label = tr("chat.type"),
                        active = textOpen,
                        activeBrush = Brush.verticalGradient(
                            listOf(Color(0xFFAF52DE), Color(0xFF7849F7))
                        ),
                        onClick = {
                            h(H.Light)
                            textOpen = true
                            showMiniMenu = false
                        }
                    )
                    val micPulse by rememberInfiniteTransition(label = "micPulse").animateFloat(
                        initialValue = 1f,
                        targetValue = 1.06f,
                        animationSpec = infiniteRepeatable(tween(550, easing = androidx.compose.animation.core.EaseInOut), RepeatMode.Reverse),
                        label = "pulse"
                    )
                    AppleGlassButton(
                        icon = if (state.recording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        label = if (state.recording) tr("chat.stop") else tr("chat.mic"),
                        active = state.recording,
                        activeBrush = Brush.verticalGradient(
                            listOf(Color(0xFFFF375F), Color(0xFFFF2D55))
                        ),
                        scaleMultiplier = if (state.recording) micPulse else 1f,
                        onClick = {
                            if (state.recording) {
                                h(H.Success)
                                onStopRecording(sendWithLiveFrame)
                                showMiniMenu = false
                            } else {
                                h(H.Medium)
                                requestMic()
                            }
                        }
                    )
                    AppleGlassButton(
                        icon = Icons.Rounded.PhotoCamera,
                        label = tr("chat.camera"),
                        active = state.attachment != null,
                        activeBrush = Brush.verticalGradient(
                            listOf(Color(0xFF32ADE6), Color(0xFF007AFF))
                        ),
                        onClick = {
                            h(H.Light)
                            requestLiveCamera()
                            showMiniMenu = false
                        }
                    )
                    AppleGlassButton(
                        icon = Icons.Rounded.Tune,
                        label = tr("chat.mainMenu"),
                        onClick = {
                            h(H.Light)
                            onMenu()
                            showMiniMenu = false
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Orb(
                    state = orbState,
                    level = smoothLevel,
                    size = 82.dp,
                    onDoublePress = {
                        h(H.Light)
                        showMiniMenu = !showMiniMenu
                    },
                    onStartDictation = {
                        h(H.Medium)
                        requestMic()
                    },
                    onStopDictation = {
                        h(H.Success)
                        onStopRecording(sendWithLiveFrame)
                    },
                    onCancelDictation = {
                        h(H.Soft)
                        onCancelRecording()
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = textOpen,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 108.dp, start = 20.dp, end = 20.dp),
            enter = scaleIn(
                spring(0.7f, 500f),
                initialScale = 0.85f,
                transformOrigin = TransformOrigin(0.5f, 1f)
            ) + fadeIn(),
            exit = scaleOut(targetScale = 0.9f) + fadeOut()
        ) {
            ComposerPill(
                state = state,
                focusRequester = inputFocus,
                onInputChange = onInputChange,
                onSend = {
                    h(H.Medium)
                    sendWithLiveFrame(onSend)
                    textOpen = false
                },
                onPickImage = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
        }
    }
}

@Composable
private fun AppleGlassButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean = false,
    activeBrush: Brush? = null,
    activeIconColor: Color = Color.White,
    scaleMultiplier: Float = 1f,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "pressScale"
    )

    val shape = RoundedCornerShape(15.dp)

    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                val totalScale = pressScale * scaleMultiplier
                scaleX = totalScale
                scaleY = totalScale
            }
            .shadow(
                elevation = if (active) 8.dp else 2.dp,
                shape = shape,
                spotColor = if (active) Color(0x38000000) else Color(0x14000000),
                ambientColor = Color(0x0F000000)
            )
            .clip(shape)
            .background(
                brush = if (active && activeBrush != null) {
                    activeBrush
                } else if (active) {
                    Brush.verticalGradient(
                        listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0xFFF2EEF7).copy(alpha = 0.42f)
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (active) 0.85f else 0.92f),
                        Color.White.copy(alpha = if (active) 0.30f else 0.25f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (active) 0.30f else 0.42f),
                            Color.Transparent
                        )
                    )
                )
        )

        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeIconColor else Ink,
            modifier = Modifier.size(22.dp)
        )
    }
}


@Composable
private fun ComposerPill(
    state: AppState,
    focusRequester: FocusRequester,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onPickImage: () -> Unit,
) {
    val canSend = !state.sending && !state.transcribing && (state.input.isNotBlank() || state.attachment != null)

    Row(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(27.dp),
                spotColor = Color(0x35000000),
                ambientColor = Color(0x18000000)
            )
            .clip(RoundedCornerShape(27.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xF5FFFFFF),
                        Color(0xDDF5F0FA)
                    )
                )
            )
            .border(
                1.2.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.95f),
                        Color.White.copy(alpha = 0.35f)
                    )
                ),
                RoundedCornerShape(27.dp)
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleControl(size = 40.dp, onClick = onPickImage) {
            Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = tr("chat.attachImage"),
                tint = Ink,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        WebTextField(
            value = state.input,
            onValueChange = onInputChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            placeholder = tr("chat.composerPh"),
            singleLine = true,
            minHeight = 40.dp,
            chrome = false,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (canSend) Color(0xFF22E5F0).copy(alpha = 0.25f) else Color(0x40FFFFFF))
                .border(1.dp, Color(0x26241329), CircleShape)
                .clickable(enabled = canSend, onClick = onSend),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = tr("chat.send"),
                tint = Ink.copy(alpha = if (canSend) 1f else 0.4f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
internal fun LiveCameraView(
    modifier: Modifier,
    onCaptureReady: (() -> Unit) -> Unit,
    onCaptureComplete: (Uri) -> Unit,
    onError: (String) -> Unit,
    cornerRadius: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember(context) { ContextCompat.getMainExecutor(context) }
    val radius = with(androidx.compose.ui.platform.LocalDensity.current) { cornerRadius.toPx() }
    val ready by androidx.compose.runtime.rememberUpdatedState(onCaptureReady)
    val complete by androidx.compose.runtime.rememberUpdatedState(onCaptureComplete)
    val failed by androidx.compose.runtime.rememberUpdatedState(onError)
    val previewView = remember(context) { PreviewView(context).apply {
        scaleType = PreviewView.ScaleType.FILL_CENTER
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    } }

    AndroidView(factory = { previewView }, modifier = modifier, update = { view ->
        view.clipToOutline = radius > 0f
        if (radius > 0f) view.outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radius)
            }
        }
    })
    androidx.compose.runtime.DisposableEffect(previewView, lifecycleOwner) {
        var active = true
        var owner: ProcessCameraProvider? = null
        var boundPreview: Preview? = null
        var boundCapture: ImageCapture? = null
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (active) try {
                val provider = future.get() // Already completed: never waits on the UI thread.
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val imageCapture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                owner = provider
                boundPreview = preview
                boundCapture = imageCapture
                ready {
                    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                    val file = File.createTempFile("vivian-live-", ".jpg", dir)
                    val output = ImageCapture.OutputFileOptions.Builder(file).build()
                    try {
                        imageCapture.takePicture(output, executor, object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                if (active) complete(Uri.fromFile(file)) else file.delete()
                            }
                            override fun onError(exception: ImageCaptureException) {
                                file.delete()
                                if (active) failed(exception.localizedMessage ?: "Camera capture failed")
                            }
                        })
                    } catch (_: Exception) {
                        file.delete()
                        if (active) failed("Camera capture failed")
                    }
                }
            } catch (error: Exception) {
                failed(error.localizedMessage ?: "Unable to open camera")
            }
        }, executor)
        onDispose {
            active = false
            val preview = boundPreview
            val capture = boundCapture
            if (preview != null && capture != null) owner?.unbind(preview, capture)
        }
    }
}

private fun formatSeconds(seconds: Int): String {
    val minutes = seconds / 60
    val rest = seconds % 60
    return "%d:%02d".format(minutes, rest)
}

private fun cleanSubtitle(text: String): String = text
    .replace(Regex("```[\\s\\S]*?```"), " ")
    .replace(Regex("(?m)^#+\\s*"), "")
    .replace(Regex("\\n{3,}"), "\n\n")
    .trim()
