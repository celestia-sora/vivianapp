package com.celestiasora.vivian.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode

/** Native route. The only optional stage is the installed local character pack, not a hosted app. */
@Composable
fun VivianCompanionHost(
    vm: VivianViewModel,
    state: AppState,
    onOpenMenu: () -> Unit,
    onSendFromCompanion: () -> Unit,
    scene: ImageBitmap?,
    modelStill: ImageBitmap? = null,
    modifier: Modifier = Modifier,
    onCall: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var open by remember(vm, state.email) { mutableStateOf(false) }
    var denied by remember(vm, state.email) { mutableStateOf(false) }
    var awaitingGrant by remember(vm, state.email) { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (awaitingGrant) { open = granted; denied = !granted }
        awaitingGrant = false
    }

    val manifest = remember(state.activeModelId, state.syncedModelPacks) {
        state.activeModelId?.let { id ->
            val pack = id.substringBefore(':')
            val path = id.substringAfter(':', "")
            if (pack.isBlank() || !state.syncedModelPacks.containsKey(pack) || path.isBlank()) null
            else StageHost.stageUrl(pack, path)
        }
    }
    val layer: (@Composable (Modifier) -> Unit)? = if (manifest == null) null else { slot ->
        Live2dStage(manifest, state.activeExpressions, state.stageResetKey, state.ttsAmplitude, slot)
    }

    if (open) {
        val relay = remember(vm) { LiveFrameRelay() }
        fun closeCamera() { relay.close(); open = false }
        Dialog(onDismissRequest = ::closeCamera, properties = DialogProperties(
            usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false,
        )) {
            LiveCompanionCamera(vm, state, relay, ::closeCamera, onSendFromCompanion, layer)
        }
    } else {
        Box(modifier.fillMaxSize()) {
            VivianCompanionNative(vm, state, onOpenMenu, onSendFromCompanion, scene, modelStill,
                onOpenCamera = if (state.recording || state.transcribing || awaitingGrant) null else ({
                    denied = false
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) open = true
                    else if (!awaitingGrant) {
                        awaitingGrant = true
                        launcher.launch(Manifest.permission.CAMERA)
                    }
                }), onCall = onCall, modelLayer = layer)
            if (denied) {
                val message = localCompanion("Allow camera access to open the live view.", "\u0e2d\u0e19\u0e38\u0e0d\u0e32\u0e15\u0e43\u0e2b\u0e49\u0e43\u0e0a\u0e49\u0e01\u0e25\u0e49\u0e2d\u0e07\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e40\u0e1b\u0e34\u0e14\u0e20\u0e32\u0e1e\u0e2a\u0e14", "\u30e9\u30a4\u30d6\u8868\u793a\u306b\u306f\u30ab\u30e1\u30e9\u306e\u8a31\u53ef\u304c\u5fc5\u8981\u3067\u3059\u3002", "\uc2e4\uc2dc\uac04 \ud654\uba74\uc744 \uc5f4\ub824\uba74 \uce74\uba54\ub77c \uad8c\ud55c\uc774 \ud544\uc694\ud574\uc694.", "\u8bf7\u5141\u8bb8\u76f8\u673a\u6743\u9650\u4ee5\u6253\u5f00\u5b9e\u65f6\u753b\u9762\u3002")
                Surface(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 72.dp),
                    shape = RoundedCornerShape(16.dp), color = Color(0xEB292429), contentColor = Color.White) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(message, Modifier.weight(1f, false).padding(start = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 14.sp)
                        IconButton({ denied = false }) { Icon(Icons.Rounded.Close, closeCameraLabel()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun closeCameraLabel() = localCompanion("Close", "\u0e1b\u0e34\u0e14", "\u9589\u3058\u308b", "\ub2eb\uae30", "\u5173\u95ed")

@Composable
private fun LiveCompanionCamera(
    vm: VivianViewModel, state: AppState, relay: LiveFrameRelay, onClose: () -> Unit, onSend: () -> Unit,
    model: (@Composable (Modifier) -> Unit)?,
) {
    val context = LocalContext.current
    val send by rememberUpdatedState(onSend)
    var capture by remember { mutableStateOf<(() -> Unit)?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val notPrepared = tr("toast.openImage")
    val micPermission = tr("chat.micPermission")
    val haptic = LocalHapticFeedback.current
    DisposableEffect(relay) {
        onDispose {
            relay.close()
            if (vm.state.value.recording) vm.cancelRecording()
        }
    }

    fun requestFrame() {
        val shutter = capture ?: return
        val draft = vm.state.value
        if (draft.sending || draft.loadingMessages || draft.recording) return
        val id = draft.conversationId
        val account = draft.email
        val text = draft.input
        if (!relay.request(matchesDraft = {
            val now = vm.state.value
            now.screen == Screen.COMPANION && now.token != null && now.email == account &&
                now.conversationId == id && now.input == text && !now.sending && !now.loadingMessages
        }, send = { send() })) return
        busy = true
        error = null
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        try { shutter() } catch (_: RuntimeException) {
            relay.failed(); busy = false; error = notPrepared
        }
    }

    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (relay.open && granted && !busy && !vm.state.value.sending) vm.startRecording(autoSendAtTimeout = false)
        else if (relay.open && !granted) error = micPermission
    }

    Box(Modifier.fillMaxSize().background(Color.Black).testTag("vivian-camera-fullscreen")) {
        LiveCameraView(Modifier.fillMaxSize(),
            onCaptureReady = { if (relay.open) capture = it },
            onCaptureComplete = { uri ->
                val ticket = relay.captured()
                if (ticket != null) {
                    vm.attachImageIfCurrent(uri, { relay.accepts(ticket) }) { prepared ->
                        val ownsResult = relay.owns(ticket)
                        val showError = !prepared && relay.accepts(ticket)
                        relay.finish(ticket, prepared)
                        if (ownsResult) { busy = false; if (showError) error = notPrepared }
                    }
                }
            },
            onError = { message ->
                if (relay.open) { relay.failed(); busy = false; error = message }
            },
        )
        model?.invoke(Modifier.fillMaxSize())
        Surface(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp), shape = CircleShape,
            color = Color(0xCC211D24), contentColor = Color.White) {
            IconButton(onClose, Modifier.testTag("vivian-camera-close")) {
                Icon(Icons.Rounded.Close, closeCameraLabel())
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 680.dp).fillMaxWidth()
            .navigationBarsPadding().imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val latestReply = state.messages.lastOrNull { it.role == "assistant" }
                ?.takeUnless { it.pending || it.failed }?.text?.trim()?.takeIf { it.isNotEmpty() }
            if (latestReply != null && !state.recording && !state.sending && !state.transcribing) {
                Surface(shape = RoundedCornerShape(15.dp), color = Color(0xD4211D24), contentColor = Color.White) {
                    Text(latestReply, Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        fontSize = 15.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            val liveStatus = error ?: state.errorBanner ?: when {
                state.recording -> trFormat("chat.listening", "%02d:%02d".format(state.recordSeconds / 60, state.recordSeconds % 60))
                state.transcribing -> tr("chat.transcribing")
                state.sending -> tr("chat.thinking")
                else -> localCompanion("Send includes the current camera frame.", "\u0e01\u0e14\u0e2a\u0e48\u0e07\u0e40\u0e1e\u0e37\u0e48\u0e2d\u0e41\u0e19\u0e1a\u0e20\u0e32\u0e1e\u0e08\u0e32\u0e01\u0e01\u0e25\u0e49\u0e2d\u0e07\u0e15\u0e2d\u0e19\u0e19\u0e35\u0e49", "\u9001\u4fe1\u3059\u308b\u3068\u4eca\u306e\u6620\u50cf\u3092\u5199\u771f\u3067\u6dfb\u4ed8\u3057\u307e\u3059\u3002", "\ubcf4\ub0b4\uba74 \uc9c0\uae08 \ubcf4\uc774\ub294 \uc7a5\uba74\uc774 \uc0ac\uc9c4\uc73c\ub85c \ucca8\ubd80\ub3fc\uc694.", "\u53d1\u9001\u65f6\u4f1a\u9644\u4e0a\u5f53\u524d\u753b\u9762\u3002")
            }
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xCC211D24), contentColor = Color.White) {
                Text(liveStatus, Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 14.sp)
            }
            val editable = !busy && !state.loadingMessages && !state.transcribing && !state.recording
            val available = editable && capture != null && !state.sending
            val dark = state.themeMode == ThemeMode.DARK || (state.themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
            CompanionComposer(state.input, vm::updateInput, CompanionColors(dark), editable, !available, state.recording,
                showSend = true, onSend = { if (available) requestFrame() }, onPhoto = null,
                onMic = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (state.recording) {
                        val id = vm.state.value.conversationId
                        vm.stopRecording(autoSend = true, sendDispatcher = {
                            if (relay.open && vm.state.value.conversationId == id) requestFrame()
                        })
                    } else if (available) {
                        error = null
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                            vm.startRecording(autoSendAtTimeout = false)
                        else microphone.launch(Manifest.permission.RECORD_AUDIO)
                    }
                })
        }
    }
}
