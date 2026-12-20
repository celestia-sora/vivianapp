package com.celestiasora.vivian.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.R
import com.celestiasora.vivian.data.ChatMessage
import com.celestiasora.vivian.data.ThemeMode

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
            Color(0xFF19191B), Color(0xFF232326), Color(0xFF434046),
            Color(0xFFF8F2F6), Color(0xFFC5BAC3), Color(0xFF2D2B30),
            Color(0xFFF5C4DC), Color(0xFF2B1622), Color(0xFFF5C4DC), Color(0xFF2B1622), Color(0xFFFFB7CC),
        )
    } else {
        ChatTones(
            Color(0xFFFCF4F8), Color(0xFFFFFAFC), Color(0xFFE6D8E0),
            Color(0xFF281824), Color(0xFF695464), Color(0xFFF8EAF2),
            Color(0xFFF7D0E3), Color(0xFF321926), Color(0xFFA33567), Color.White, Color(0xFF9E2851),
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
    var preparing by remember { mutableStateOf(false) }
    var micError by remember { mutableStateOf(false) }
    var followedConversation by remember { mutableStateOf<String?>(null) }
    var followedUserMessage by remember { mutableStateOf<String?>(null) }
    val canUseInput = !state.sending && !state.loadingMessages && !state.recording && !state.transcribing
    val canSend = canUseInput && !preparing && (state.input.isNotBlank() || state.attachment != null)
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
        if (state.messages.isEmpty()) return@LaunchedEffect
        val layout = listState.layoutInfo
        val atTail = (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= layout.totalItemsCount - 3
        val latestUser = state.messages.lastOrNull { it.role == "user" }?.id
        val changedConversation = followedConversation != state.conversationId
        val justSent = state.sending && latestUser != null && latestUser != followedUserMessage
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
                action = onOpenMenu,
                tones = tones,
                modifier = Modifier.align(Alignment.CenterStart),
            ) { Icon(Icons.Rounded.Menu, contentDescription = tr("chat.mainMenu")) }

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
                Text("Vivian", style = MaterialTheme.typography.titleSmall, color = tones.text, fontWeight = FontWeight.SemiBold)
            }

            if (onCall != null) {
                ChatHeaderAction(
                    action = onCall,
                    tones = tones,
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = uiText("Call Vivian", "โทรหา Vivian", "Vivian に電話", "Vivian에게 전화", "呼叫 Vivian"))
                }
            }
        }

        val contentWidth = Modifier.widthIn(max = 800.dp).fillMaxWidth()
        Box(contentWidth.weight(1f)) {
            when {
                state.loadingMessages && state.messages.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center).size(24.dp), color = tones.action, strokeWidth = 2.dp)
                state.messages.isEmpty() -> Column(
                    Modifier.align(Alignment.Center).padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        uiText("Welcome back ✨", "กลับมาแล้ว ✨", "おかえり ✨", "어서 와요 ✨", "欢迎回来 ✨"),
                        style = MaterialTheme.typography.headlineMedium, color = tones.text, textAlign = TextAlign.Center,
                    )
                    Text(
                        uiText("What’s on your mind?", "วันนี้อยากคุยเรื่องอะไร?", "今日は何を話そう？", "오늘은 어떤 얘기를 할까요?", "今天想聊些什么？"),
                        style = MaterialTheme.typography.titleMedium, color = tones.muted, textAlign = TextAlign.Center,
                    )
                }
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.messages, key = { it.id }) { NativeChatBubble(it, tones) }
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
                        TextButton(onClick = vm::retryLast, enabled = !state.sending) {
                            Text(uiText("Retry", "ลองอีกครั้ง", "再試行", "다시 시도", "重试"), color = tones.action)
                        }
                    }
                    IconButton(onClick = { micError = false; vm.clearError() }) {
                        Icon(Icons.Rounded.Close, uiText("Dismiss error", "ปิดข้อความแจ้งเตือน", "エラーを閉じる", "오류 닫기", "关闭错误"), tint = tones.muted)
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
                    IconButton(onClick = vm::clearAttachment, enabled = !preparing) {
                        Icon(Icons.Rounded.Close, uiText("Remove photo", "เอารูปออก", "写真を削除", "사진 제거", "移除照片"), tint = tones.text)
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
                Modifier.fillMaxWidth().clip(shape).background(tones.surface).border(1.dp, tones.border, shape).padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    enabled = canUseInput && !preparing,
                    onClick = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                ) {
                    Icon(Icons.Rounded.Add, tr("chat.attachImage"), tint = if (canUseInput && !preparing) tones.text else tones.muted)
                }
                BasicTextField(
                    value = state.input,
                    onValueChange = vm::updateInput,
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    enabled = !state.loadingMessages && !state.recording && !state.transcribing,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = tones.text),
                    cursorBrush = SolidColor(tones.action),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (canSend) vm.send() }),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (state.input.isEmpty()) Text(tr("chat.composerPh"), color = tones.muted, style = MaterialTheme.typography.bodyLarge)
                            field()
                        }
                    },
                )
                when {
                    state.recording -> IconButton(onClick = { vm.stopRecording(autoSend = false) }) {
                        Icon(Icons.Rounded.Stop, tr("chat.stop"), tint = tones.error)
                    }
                    state.input.isNotBlank() || state.attachment != null -> IconButton(onClick = vm::send, enabled = canSend) {
                        Surface(Modifier.size(34.dp), CircleShape, color = if (canSend) tones.action else tones.incoming, contentColor = if (canSend) tones.onAction else tones.muted) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.Send, tr("chat.send"), Modifier.size(17.dp))
                            }
                        }
                    }
                    else -> IconButton(
                        enabled = canUseInput && !preparing,
                        onClick = {
                            micError = false
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                vm.startRecording(autoSendAtTimeout = false)
                            } else requestMic.launch(Manifest.permission.RECORD_AUDIO)
                        },
                    ) { Icon(Icons.Rounded.Mic, tr("chat.mic"), tint = if (canUseInput && !preparing) tones.text else tones.muted) }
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
private fun NativeChatBubble(message: ChatMessage, tones: ChatTones) {
    val outgoing = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start) {
        val shape = RoundedCornerShape(22.dp)
        if (message.pending) {
            Text(
                tr("chat.thinking"),
                Modifier.clip(shape).background(tones.incoming).padding(horizontal = 15.dp, vertical = 9.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium, color = tones.muted,
            )
        } else {
            Text(
                message.text,
                Modifier.fillMaxWidth(0.86f).wrapContentWidth(if (outgoing) Alignment.End else Alignment.Start).clip(shape)
                    .background(if (outgoing) tones.outgoing else tones.incoming)
                    .padding(horizontal = 15.dp, vertical = 9.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = if (outgoing) tones.onOutgoing else tones.text,
            )
        }
    }
}
