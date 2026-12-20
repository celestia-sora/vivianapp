package com.celestiasora.vivian.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.data.Screen

internal data class CompanionActions(
    val current: () -> AppState,
    val input: (String) -> Unit,
    val send: () -> Unit,
    val attachImage: (Uri, () -> Boolean, (Boolean) -> Unit) -> Unit,
    val clearAttachment: () -> Unit,
    val clearError: () -> Unit,
    val startRecording: () -> Unit,
    val stopRecording: (() -> Unit) -> Unit,
    val stopRecordingToDraft: () -> Unit,
    val cancelRecording: () -> Unit,
    val micEnabled: Boolean = true,
    val maySendLive: (AppState) -> Boolean = { it.token != null },
)

/** The scene, live camera, and local Live2D stage share one native Companion slot. */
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
    onOpenCharacter: (() -> Unit)? = null,
) {
    val active3D = state.activeNativeAvatar3D()
    val manifest = remember(state.activeModelId, state.syncedModelPacks) {
        state.activeModelId?.let { id ->
            val pack = id.substringBefore(':')
            val path = id.substringAfter(':', "")
            if (pack.isBlank() || !state.syncedModelPacks.containsKey(pack) || path.isBlank()) null
            else StageHost.stageUrl(pack, path)
        }
    }
    val layer: (@Composable (Modifier) -> Unit)? = when {
        active3D != null -> { slot ->
            NativeAvatar3D(active3D, slot, state.activeExpressions, state.ttsAmplitude, state.stageResetKey, onOpenCharacter = onOpenCharacter)
        }
        manifest?.endsWith(".model3.json", true) == true -> { slot ->
            Live2dStage(manifest, state.activeExpressions, state.stageResetKey, state.ttsAmplitude, slot)
        }
        else -> null
    }
    CompanionNativeHost(
        state = state,
        actions = CompanionActions(
            current = { vm.state.value }, input = vm::updateInput, send = onSendFromCompanion,
            attachImage = vm::attachImageIfCurrent, clearAttachment = vm::clearAttachment,
            clearError = vm::clearError,
            startRecording = { vm.startRecording(autoSendAtTimeout = false) },
            stopRecording = { ready -> vm.stopRecording(autoSend = true, sendDispatcher = { ready() }) },
            stopRecordingToDraft = { vm.stopRecording(autoSend = false) }, cancelRecording = vm::cancelRecording,
        ),
        onOpenMenu = onOpenMenu, scene = scene, modelStill = modelStill, modifier = modifier,
        onCall = onCall, modelLayer = layer,
    )
}

private class InlineCameraSession {
    val relay = LiveFrameRelay()
    var shutter by mutableStateOf<(() -> Unit)?>(null)
    var busy by mutableStateOf(false)
}

@Composable
internal fun CompanionNativeHost(
    state: AppState,
    actions: CompanionActions,
    onOpenMenu: () -> Unit,
    scene: ImageBitmap?,
    modelStill: ImageBitmap? = null,
    modifier: Modifier = Modifier,
    onCall: (() -> Unit)? = null,
    modelLayer: (@Composable (Modifier) -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentActions by rememberUpdatedState(actions)
    var live by remember(state.email) { mutableStateOf<InlineCameraSession?>(null) }
    var notice by remember(state.email) { mutableStateOf<String?>(null) }
    var awaitingGrant by remember(state.email) { mutableStateOf(false) }
    val notPrepared = tr("toast.openImage")
    val permissionNotice = localCompanion(
        "Allow camera access to open the live view.", "อนุญาตให้ใช้กล้องเพื่อเปิดภาพสด", "ライブ表示にはカメラの許可が必要です。",
        "실시간 화면을 열려면 카메라 권한이 필요해요.", "请允许使用相机以打开实时画面。",
    )
    val cameraFailed = localCompanion(
        "Couldn't open the camera.", "เปิดกล้องไม่สำเร็จ", "カメラを開けませんでした。", "카메라를 열 수 없어요.", "无法打开相机。",
    )

    fun closeCamera() {
        live?.relay?.close()
        live = null
        notice = null
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (awaitingGrant && currentActions.current().screen == Screen.COMPANION) {
            if (granted) live = InlineCameraSession() else notice = permissionNotice
        }
        awaitingGrant = false
    }

    val session = live
    DisposableEffect(session) { onDispose { session?.relay?.close() } }
    BackHandler(enabled = session != null, onBack = ::closeCamera)

    fun requestFrame(send: Boolean) {
        val active = live ?: return
        val capture = active.shutter ?: return
        val draft = currentActions.current()
        if (draft.sending || draft.loadingMessages || draft.recording) return
        if (!active.relay.request(matchesDraft = {
            val now = currentActions.current()
            now.screen == Screen.COMPANION && now.email == draft.email &&
                now.conversationId == draft.conversationId && now.input == draft.input &&
                !now.sending && !now.loadingMessages && (!send || currentActions.maySendLive(now))
        }, send = { if (send) currentActions.send() })) return
        active.busy = true
        notice = null
        try { capture() } catch (_: RuntimeException) {
            active.relay.failed()
            active.busy = false
            notice = notPrepared
        }
    }

    val cameraSlot: (@Composable (Modifier) -> Unit)? = if (session == null) null else { slot ->
        Box(slot.background(Color.Black).testTag("vivian-camera-inline")) {
            LiveCameraView(
                Modifier.fillMaxSize(), cornerRadius = CompanionFrameRadius,
                onCaptureReady = { if (session.relay.open) session.shutter = it },
                onCaptureComplete = { uri ->
                    val ticket = session.relay.captured()
                    if (ticket == null) {
                        deleteCompanionCapture(uri)
                    } else {
                        currentActions.attachImage(uri, { session.relay.accepts(ticket) }) { prepared ->
                            deleteCompanionCapture(uri)
                            val owns = session.relay.owns(ticket)
                            val showError = !prepared && session.relay.accepts(ticket)
                            session.relay.finish(ticket, prepared)
                            if (owns) {
                                session.busy = false
                                if (showError) notice = notPrepared
                            }
                        }
                    }
                },
                onError = {
                    if (session.relay.open) {
                        val ready = session.shutter != null
                        session.relay.failed()
                        session.busy = false
                        if (!ready) closeCamera()
                        notice = if (ready) notPrepared else cameraFailed
                    }
                },
            )
        }
    }

    VivianCompanionNative(
        state, actions, onOpenMenu, scene, modelStill, modifier, onCall, modelLayer, cameraSlot,
        cameraOpening = awaitingGrant, liveReady = session?.shutter != null, liveBusy = session?.busy == true,
        liveNotice = notice, dismissLiveNotice = { notice = null },
        onToggleCamera = {
            if (live != null) closeCamera()
            else if (!awaitingGrant && !state.recording && !state.transcribing) {
                notice = null
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    live = InlineCameraSession()
                } else {
                    awaitingGrant = true
                    permission.launch(Manifest.permission.CAMERA)
                }
            }
        },
        onLiveFrame = ::requestFrame,
    )
}
