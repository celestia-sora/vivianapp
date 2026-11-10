package com.celestiasora.vivian.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.celestiasora.vivian.data.ChatMessage
import com.celestiasora.vivian.ui.theme.Blush
import com.celestiasora.vivian.ui.theme.Lavender
import com.celestiasora.vivian.ui.theme.LavenderSoft
import com.celestiasora.vivian.ui.theme.Mint
import com.celestiasora.vivian.ui.theme.Orchid
import com.celestiasora.vivian.ui.theme.Plum
import com.celestiasora.vivian.ui.theme.PlumDeep
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ChatScreen(
    state: AppState,
    background: ImageBitmap?,
    onMenu: () -> Unit,
    onOpenConversations: () -> Unit,
    onNewConversation: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttachPhoto: (Uri) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onClearAttachment: () -> Unit,
    onStopSpeaking: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
) {
    val context = LocalContext.current
    var micMessage by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAttachPhoto(uri)
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            micMessage = null
            onStartRecording()
        } else {
            micMessage = "ต้องอนุญาตไมโครโฟนก่อนจึงจะพูดกับ Vivian ได้"
        }
    }

    val requestMic = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) onStartRecording() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    Box(Modifier.fillMaxSize()) {
        StageBackground(scene = background)
        Column(Modifier.fillMaxSize()) {
            VivianTopBar(
                title = state.conversationTitle.ifBlank { "Vivian" },
                subtitle = state.companion?.let { "${moodLabel(it.mood)} · สนิท ${it.familiarity}%" }
                    ?: "พร้อมฟังคุณเสมอ",
                leading = {
                    IconButton(onClick = onMenu) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "เมนู",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                trailing = {
                    IconButton(onClick = onOpenConversations) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "บทสนทนา",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    TextButton(onClick = onNewConversation) {
                        Text("ใหม่", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                },
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.messages.size <= 2) {
                    item(key = "hero") { ChatHero(state) }
                }
                items(state.messages, key = { it.id }) { message ->
                    MessageBubble(message)
                }
                if (state.loadingMessages) {
                    item(key = "loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                item(key = "tail") { Spacer(Modifier.height(4.dp)) }
            }

            state.errorBanner?.let { error ->
                ErrorBanner(
                    message = error,
                    canRetry = state.lastFailedText != null,
                    onRetry = onRetry,
                    onDismiss = onDismissError,
                )
            }
            micMessage?.let { message ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = Blush,
                    )
                    TextButton(onClick = { micMessage = null }) {
                        Text("ปิด", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (state.attachment != null) {
                AttachmentPreview(state, onClearAttachment)
            }

            if (state.recording) {
                RecordingBar(
                    seconds = state.recordSeconds,
                    onCancel = onCancelRecording,
                    onStop = onStopRecording,
                )
            } else {
                Composer(
                    state = state,
                    onInputChange = onInputChange,
                    onSend = onSend,
                    onPickImage = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onMic = requestMic,
                    onStopSpeaking = onStopSpeaking,
                )
            }
        }
    }

    LaunchedEffect(state.messages.size, state.sending) {
        val count = listState.layoutInfo.totalItemsCount
        if (count > 0) runCatching { listState.animateScrollToItem(count - 1) }
    }
}

@Composable
private fun ChatHero(state: AppState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VivianOrb(
            size = 116.dp,
            speaking = state.speaking,
            thinking = state.sending || state.transcribing,
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusDot(active = !state.sending)
            Spacer(Modifier.width(6.dp))
            Text(
                text = when {
                    state.transcribing -> "กำลังฟังเสียงของคุณ…"
                    state.sending -> "Vivian กำลังคิด…"
                    state.speaking -> "Vivian กำลังพูด…"
                    else -> "Vivian ออนไลน์"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "พิมพ์ เล่า หรือส่งรูปให้ Vivian ก็ได้นะ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val mine = message.role != "assistant"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (mine) 20.dp else 6.dp,
                bottomEnd = if (mine) 6.dp else 20.dp,
            ),
            color = if (mine) Lavender.copy(alpha = 0.92f) else glassFill(0.09f),
            border = if (mine) null else BorderStroke(1.dp, glassBorder()),
            modifier = Modifier.widthIn(max = 316.dp),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                if (message.pending) {
                    TypingDots()
                } else {
                    SelectionContainer {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (mine) Plum else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (message.hasImage) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = if (mine) Plum.copy(alpha = 0.6f) else Lavender.copy(alpha = 0.7f),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "แนบรูปภาพ",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (mine) Plum.copy(alpha = 0.6f) else Lavender.copy(alpha = 0.7f),
                        )
                    }
                }
                val clock = formatClock(message.timestamp)
                if (clock != null) {
                    Text(
                        text = if (message.failed) "ส่งไม่สำเร็จ · $clock" else clock,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 10.sp,
                        color = if (message.failed) {
                            Blush
                        } else if (mine) {
                            Plum.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing), RepeatMode.Restart),
        label = "typing-phase",
    )
    Row(
        modifier = Modifier.padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val active = (phase.toInt() % 3) == index
            Box(
                Modifier
                    .size(if (active) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (active) 0.95f else 0.4f))            )
        }
    }
}

@Composable
private fun AttachmentPreview(state: AppState, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            androidx.compose.foundation.Image(
                bitmap = state.attachment!!.preview,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onClear, modifier = Modifier.size(20.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "เอารูปออก",
                        modifier = Modifier.size(13.dp),
                        tint = Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "รูปจะถูกส่งพร้อมข้อความถัดไป",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RecordingBar(seconds: Int, onCancel: () -> Unit, onStop: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "recording")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "record-pulse",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .background(glassFill(0.08f), RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(Blush.copy(alpha = pulse))
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "กำลังบันทึก ${formatSeconds(seconds)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onCancel) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "ยกเลิก",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            onClick = onStop,
            shape = CircleShape,
            color = Lavender,
            modifier = Modifier.size(46.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "หยุดบันทึก",
                    tint = Plum,
                )
            }
        }
    }
}

@Composable
private fun Composer(
    state: AppState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onPickImage: () -> Unit,
    onMic: () -> Unit,
    onStopSpeaking: () -> Unit,
) {
    val canSend = !state.sending && !state.transcribing && (state.input.isNotBlank() || state.attachment != null)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        if (state.speaking) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Vivian กำลังพูด…",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onStopSpeaking) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("หยุด", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = glassFill(0.09f),
            border = BorderStroke(1.dp, glassBorder()),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(onClick = onPickImage) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "แนบรูป",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextField(
                    value = state.input,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = if (state.transcribing) "กำลังถอดเสียง…" else "เล่าให้ Vivian ฟัง…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    maxLines = 5,
                    shape = RoundedCornerShape(20.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onMic, enabled = !state.transcribing) {
                    if (state.transcribing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "พูดกับ Vivian",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSend) {
                                Brush.linearGradient(listOf(LavenderSoft, Lavender, Orchid))
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                    )
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.sending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Plum,
                        )
                    } else {
                        IconButton(onClick = onSend, enabled = canSend) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = "ส่ง",
                                modifier = Modifier.size(20.dp),
                                tint = if (canSend) Plum else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF4A1526).copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Blush.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFFFD9E1),
            )
            if (canRetry) {
                TextButton(onClick = onRetry) {
                    Text("ลองใหม่", color = Lavender)
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "ปิด",
                    tint = Color(0xFFFFD9E1),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun formatClock(timestamp: String): String? {
    if (timestamp.isBlank()) return null
    val pattern = DateTimeFormatter.ofPattern("HH:mm")
    return runCatching {
        OffsetDateTime.parse(timestamp).atZoneSameInstant(ZoneId.systemDefault()).format(pattern)
    }.recoverCatching {
        Instant.parse(timestamp).atZone(ZoneId.systemDefault()).format(pattern)
    }.getOrNull()
}

private fun formatSeconds(seconds: Int): String {
    val minutes = seconds / 60
    val rest = seconds % 60
    return "%d:%02d".format(minutes, rest)
}

fun moodLabel(mood: String): String = when (mood) {
    "warm" -> "อบอุ่น"
    "playful" -> "ขี้เล่น"
    "tired" -> "เหนื่อยเล็กน้อย"
    "melancholy" -> "เศร้า ๆ"
    "yandere" -> "หวง"
    else -> "สงบ"
}
