package com.celestiasora.vivian.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.ConversationSummary
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.ui.theme.Lavender
import com.celestiasora.vivian.ui.theme.LavenderSoft
import com.celestiasora.vivian.ui.theme.Orchid
import com.celestiasora.vivian.ui.theme.Plum
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    vm: VivianViewModel,
    state: AppState,
    background: ImageBitmap?,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var showConversations by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    LaunchedEffect(state.toast) {
        val message = state.toast ?: return@LaunchedEffect
        vm.consumeToast()
        snackbar.showSnackbar(message)
    }

    BackHandler(enabled = state.screen != Screen.CHAT) {
        vm.navigate(Screen.CHAT)
    }

    val closeDrawerAnd: (() -> Unit) -> Unit = { action ->
        scope.launch {
            drawerState.close()
            action()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(300.dp),
            ) {
                DrawerContent(
                    state = state,
                    onNavigate = { screen -> closeDrawerAnd { vm.navigate(screen) } },
                    onNewConversation = { closeDrawerAnd { vm.newConversation() } },
                    onOpenConversations = {
                        closeDrawerAnd {
                            vm.refreshConversations()
                            showConversations = true
                        }
                    },
                    onSignOut = { closeDrawerAnd { vm.signOut() } },
                )
            }
        },
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (state.screen) {
                    Screen.CHAT -> ChatScreen(
                        state = state,
                        background = background,
                        onMenu = { scope.launch { drawerState.open() } },
                        onOpenConversations = {
                            vm.refreshConversations()
                            showConversations = true
                        },
                        onNewConversation = { vm.newConversation() },
                        onInputChange = vm::updateInput,
                        onSend = vm::send,
                        onAttachPhoto = vm::attachImage,
                        onStartRecording = { vm.startRecording() },
                        onStopRecording = vm::stopRecording,
                        onCancelRecording = vm::cancelRecording,
                        onClearAttachment = vm::clearAttachment,
                        onStopSpeaking = vm::stopSpeaking,
                        onRetry = vm::retryLast,
                        onDismissError = vm::clearError,
                    )

                    Screen.MEMORY -> MemoryScreen(
                        state = state,
                        onBack = { vm.navigate(Screen.CHAT) },
                        onRefresh = vm::refreshMemories,
                        onSave = vm::saveMemory,
                        onDelete = vm::deleteMemory,
                    )

                    Screen.SCENES -> ScenesScreen(
                        state = state,
                        background = background,
                        onBack = { vm.navigate(Screen.CHAT) },
                        onRefresh = vm::refreshScenes,
                        onSelect = vm::selectScene,
                        onAddFromUrl = vm::addSceneFromUrl,
                        onUpload = vm::uploadScene,
                        onDelete = vm::deleteScene,
                        loadThumbnail = { url -> vm.loadThumbnail(url) },
                        cachedThumbnail = { url -> vm.cachedThumbnail(url) },
                    )

                    Screen.SETTINGS -> SettingsScreen(
                        state = state,
                        onBack = { vm.navigate(Screen.CHAT) },
                        onLanguage = vm::setLanguage,
                        onMuted = vm::setMuted,
                        onTheme = vm::setTheme,
                        onSaveInstructions = vm::saveInstructions,
                        onSetBaseUrl = vm::setBaseUrl,
                        onReset = vm::resetVivian,
                        onSignOut = vm::signOut,
                    )
                }
            }
        }
    }

    if (showConversations) {
        ModalBottomSheet(
            onDismissRequest = { showConversations = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) },
        ) {
            ConversationsSheet(
                state = state,
                onClose = { showConversations = false },
                onNew = {
                    showConversations = false
                    vm.newConversation()
                },
                onOpen = { id ->
                    showConversations = false
                    vm.openConversation(id)
                },
                onDelete = vm::deleteConversation,
            )
        }
    }
}

@Composable
private fun DrawerContent(
    state: AppState,
    onNavigate: (Screen) -> Unit,
    onNewConversation: () -> Unit,
    onOpenConversations: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxHeight()
            .padding(vertical = 18.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VivianOrb(52.dp, speaking = state.speaking)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Vivian",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = state.email.ifBlank { "เพื่อนคู่ใจของคุณ" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Surface(
                onClick = onNewConversation,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "เริ่มบทสนทนาใหม่",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        DrawerItem(
            icon = Icons.AutoMirrored.Rounded.Chat,
            label = "แชทกับ Vivian",
            selected = state.screen == Screen.CHAT,
            onClick = { onNavigate(Screen.CHAT) },
        )
        DrawerItem(
            icon = Icons.Rounded.Favorite,
            label = "ความทรงจำ",
            selected = state.screen == Screen.MEMORY,
            badge = state.memories.size.takeIf { it > 0 }?.toString(),
            onClick = { onNavigate(Screen.MEMORY) },
        )
        DrawerItem(
            icon = Icons.Rounded.Image,
            label = "ฉาก",
            selected = state.screen == Screen.SCENES,
            badge = state.scenes.size.takeIf { it > 0 }?.toString(),
            onClick = { onNavigate(Screen.SCENES) },
        )
        DrawerItem(
            icon = Icons.Rounded.Settings,
            label = "ตั้งค่า",
            selected = state.screen == Screen.SETTINGS,
            onClick = { onNavigate(Screen.SETTINGS) },
        )

        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
        Spacer(Modifier.height(10.dp))
        DrawerItem(
            icon = Icons.AutoMirrored.Rounded.Chat,
            label = "บทสนทนาที่ผ่านมา",
            selected = false,
            onClick = onOpenConversations,
        )

        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ออกจากระบบ",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(19.dp),
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        if (badge != null) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConversationsSheet(
    state: AppState,
    onClose: () -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp)
            .padding(bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "บทสนทนา",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = onNew,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("ใหม่", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "ปิด",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.conversations.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VivianOrb(56.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (state.loadingConversations) "กำลังโหลดบทสนทนา…" else "ยังไม่มีบทสนทนาที่บันทึกไว้",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(state.conversations, key = { it.id }) { conversation ->
                    ConversationRow(
                        conversation = conversation,
                        active = conversation.id == state.conversationId,
                        onClick = { onOpen(conversation.id) },
                        onDelete = { onDelete(conversation.id) },
                    )
                }
                item(key = "bottom") { Spacer(Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: ConversationSummary,
    active: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (active) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = conversation.title.ifBlank { "บทสนทนา" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatConversationTime(conversation.updatedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "ลบบทสนทนา",
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
    }
}

private fun formatConversationTime(timestamp: Long): String {
    if (timestamp <= 0L) return "剛剛"
    val formatter = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.forLanguageTag("th-TH"))
    return runCatching {
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(formatter)
    }.getOrDefault("")
}

/** Gradient accent for the drawer footer. */
@Composable
private fun DrawerAccent() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Orchid, Color.Transparent)))
    )
}

