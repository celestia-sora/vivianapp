package com.celestiasora.vivian.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.ChatMessage
import com.celestiasora.vivian.data.ConversationSummary
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.BorderInkSoft
import com.celestiasora.vivian.ui.theme.DangerInk
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkFaint
import com.celestiasora.vivian.ui.theme.InkMuted
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PanelSurface(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        StageGradient()
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x38241329))
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xB8FFFFFF))
        ) {
            content()
        }
    }
}

@Composable
fun MainShell(
    vm: VivianViewModel,
    state: AppState,
    background: ImageBitmap?,
) {
    val snackbar = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    var snackbarJob by remember { mutableStateOf<Job?>(null) }
    var historyOpen by remember { mutableStateOf(false) }
    var showPersonality by remember { mutableStateOf(false) }
    LaunchedEffect(historyOpen) { if (historyOpen) vm.refreshConversations() }

    LaunchedEffect(state.toast) {
        val message = state.toast ?: return@LaunchedEffect
        snackbarJob?.cancel()
        // The state-keyed effect ends when the event is consumed; its snackbar must not.
        snackbarJob = snackbarScope.launch { snackbar.showSnackbar(message) }
        vm.consumeToast()
    }

    LaunchedEffect(state.screen) {
        when (state.screen) {
            Screen.CONVERSATIONS -> vm.refreshConversations()
            Screen.STATUS -> vm.checkCloudStatus()
            else -> Unit
        }
    }

    BackHandler(enabled = state.screen != Screen.CHAT) {
        vm.navigate(when (state.screen) {
            Screen.CHARACTER -> Screen.COMPANION
            Screen.PLUGINS -> Screen.SETTINGS
            Screen.MENU, Screen.COMPANION -> Screen.CHAT
            else -> Screen.MENU
        })
    }

    val showPanel = state.screen != Screen.CHAT && state.screen != Screen.COMPANION
    val animatedDim by animateFloatAsState(
        targetValue = if (showPanel) 0.3f else 0f,
        animationSpec = tween(250),
        label = "shell-dim"
    )

    Box(Modifier.fillMaxSize()) {
     VivianDockFrame(state.screen, state.themeMode, vm::navigate) {
      Box(Modifier.fillMaxSize()) {
        if (state.screen == Screen.COMPANION) ChatScreen(
            state = state,
            background = background,
            onMenu = { historyOpen = true },
            onOpenSettings = { vm.navigate(Screen.SETTINGS) },
            onOpenConversations = { vm.navigate(Screen.CONVERSATIONS) },
            onNewConversation = { vm.newConversation() },
            onInputChange = vm::updateInput,
            onSend = vm::send,
            onAttachPhoto = { uri, onPrepared -> vm.attachImage(uri, onPrepared) },
            onStartRecording = { vm.startRecording() },
            onStopRecording = { sendDispatcher -> vm.stopRecording(sendDispatcher = sendDispatcher) },
            onCancelRecording = vm::cancelRecording,
            onClearAttachment = vm::clearAttachment,
            onStopSpeaking = vm::stopSpeaking,
            onRetry = vm::retryLast,
            onDismissError = vm::clearError,
        ) else if (state.screen == Screen.CHAT) NativeTextChat(vm = vm, state = state, onOpenMenu = { historyOpen = true })

        if (animatedDim > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = animatedDim))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (state.screen == Screen.MENU) vm.navigate(Screen.CHAT)
                            else vm.navigate(Screen.MENU)
                        }
                    )
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showPanel,
            enter = scaleIn(
                spring(0.7f, 500f),
                initialScale = 0.85f,
                transformOrigin = TransformOrigin(0.5f, 1f)
            ) + fadeIn(),
            exit = scaleOut(targetScale = 0.9f) + fadeOut(),
        ) {
            when (state.screen) {
                Screen.MENU -> {
                    VivianWebMore(
                        onOpenDrawer = { historyOpen = true },
                        themeMode = state.themeMode,
                        onNavigate = { showPersonality = false; vm.navigate(it) },
                        onPersonality = { showPersonality = true; vm.navigate(Screen.SETTINGS) },
                    )
                }

                Screen.CONVERSATIONS -> PanelSurface {
                    ConversationsPanel(
                        state = state,
                        onBack = {
                            if (state.previewConversationId != null) {
                                vm.dismissPreview()
                            } else {
                                vm.navigate(Screen.MENU)
                            }
                        },
                        onClose = {
                            vm.dismissPreview()
                            vm.navigate(Screen.CHAT)
                        },
                        onNew = {
                            vm.dismissPreview()
                            vm.newConversation()
                        },
                        onPreview = vm::previewConversation,
                        onContinue = {
                            vm.openConversationFromPreview()
                            vm.navigate(Screen.CHAT)
                        },
                        onDeletePreview = vm::deleteConversationFromPreview,
                        onDismissPreview = vm::dismissPreview,
                    )
                }

                Screen.MEMORY -> PanelSurface {
                    MemoryScreen(
                        state = state,
                        onBack = { vm.navigate(Screen.MENU) },
                        onClose = { vm.navigate(Screen.CHAT) },
                        onRefresh = vm::refreshMemories,
                        onSave = vm::saveMemory,
                        onDelete = vm::deleteMemory,
                        onGenerateSummary = vm::generateMemorySummary,
                        onSaveSummary = vm::saveMemorySummary,
                    )
                }

                Screen.SCENES -> PanelSurface {
                    ScenesScreen(
                        state = state,
                        background = background,
                        onBack = { vm.navigate(Screen.MENU) },
                        onClose = { vm.navigate(Screen.CHAT) },
                        onRefresh = vm::refreshScenes,
                        onSelect = vm::selectScene,
                        onAddFromUrl = vm::addSceneFromUrl,
                        onUpload = vm::uploadScene,
                        onDelete = vm::deleteScene,
                        loadThumbnail = { url -> vm.loadThumbnail(url) },
                        cachedThumbnail = { url -> vm.cachedThumbnail(url) },
                    )
                }

                Screen.CHARACTER -> PanelSurface {
                    CharacterScreen(
                        state = state,
                        onBack = { vm.navigate(Screen.COMPANION) },
                        onClose = { vm.navigate(Screen.COMPANION) },
                        onRefreshModels = vm::refreshModels,
                        onSyncModel = vm::syncModel,
                        onSelectModel = vm::selectModel,
                        onUnloadModel = vm::unloadModel,
                        onDeleteDeviceModel = vm::deleteModelFromDevice,
                        onDeleteCloudModel = vm::deleteModelFromCloud,
                        onUploadZip = vm::uploadModelZip,
                        onSetTextureQuality = vm::setTextureQuality,
                        onToggleExpression = vm::toggleExpression,
                        onReloadModel = vm::reloadModel,
                        onResetPosition = vm::resetModelPosition,
                    )
                }

                Screen.VOICE -> PanelSurface {
                    VoiceScreen(
                        state = state,
                        onBack = { vm.navigate(Screen.MENU) },
                        onClose = { vm.navigate(Screen.CHAT) },
                        onLanguage = vm::setLanguage,
                        onMuted = vm::setMuted,
                    )
                }

                Screen.STATUS -> PanelSurface {
                    StatusScreen(
                        state = state,
                        onBack = { vm.navigate(Screen.MENU) },
                        onClose = { vm.navigate(Screen.CHAT) },
                    )
                }

                Screen.SETTINGS -> VivianWebSettingsHome(
                    state = state,
                    onBack = { showPersonality = false; vm.navigate(Screen.MENU) },
                    onOpenDrawer = { historyOpen = true },
                    onThemeChange = vm::setTheme,
                    onReplyLanguage = vm::setLanguage,
                    onPlugins = { vm.navigate(Screen.PLUGINS) },
                    onStorage = { vm.navigate(Screen.STATUS) },
                    onCheckUpdates = { vm.checkForUpdates(manual = true) },
                    onSaveInstructions = vm::saveInstructions,
                    onReset = vm::resetVivian,
                    onSignOut = vm::signOut,
                    openPersonality = showPersonality,
                )

                Screen.PLUGINS -> NativePluginsScreen(state.token, state.themeMode, onBack = { vm.navigate(Screen.SETTINGS) })
                Screen.CHAT, Screen.COMPANION -> Unit
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }

     }
     NativeHistoryDrawer(visible = historyOpen, state = state, onDismiss = { historyOpen = false },
         onNavigate = vm::navigate, onNew = vm::newConversation, onOpen = vm::openConversation,
         onRefresh = vm::refreshConversations, onLoadMore = vm::loadMoreConversations,
         hasMore = state.conversationsHasMore, loadingMore = state.loadingMoreConversations, loadError = state.conversationLoadError)
    }
}

@Composable
private fun MenuPanel(
    onClose: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onNewConversation: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PanelHeader(
            eyebrow = "Vivian / Menu",
            title = tr("title.menu"),
            onClose = onClose,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0xFFE0D6FF))
                    .clickable(onClick = onNewConversation)
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = Ink, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = tr("menu.newChat"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = Ink),
                )
            }

            Spacer(Modifier.height(10.dp))

            MenuItem(Icons.AutoMirrored.Rounded.Chat, tr("title.conversations"), onNavigate, Screen.CONVERSATIONS)
            MenuItem(Icons.Rounded.Psychology, tr("title.memories"), onNavigate, Screen.MEMORY)
            MenuItem(Icons.Rounded.Checkroom, tr("title.character"), onNavigate, Screen.CHARACTER)
            MenuItem(Icons.Rounded.Image, tr("title.scenes"), onNavigate, Screen.SCENES)
            MenuItem(Icons.AutoMirrored.Rounded.VolumeUp, tr("title.voice"), onNavigate, Screen.VOICE)
            MenuItem(Icons.Rounded.BarChart, tr("title.status"), onNavigate, Screen.STATUS)
            MenuItem(Icons.Rounded.Tune, tr("title.settings"), onNavigate, Screen.SETTINGS)
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun MenuItem(
    icon: ImageVector,
    label: String,
    onNavigate: (Screen) -> Unit,
    target: Screen,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.5.dp)
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x66FFFFFF))
            .border(1.dp, Color(0x1F241329), RoundedCornerShape(14.dp))
            .clickable { onNavigate(target) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(fontFamily = SystemSans, fontSize = 14.sp, color = Ink),
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Ink.copy(alpha = 0.65f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ConversationsPanel(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onNew: () -> Unit,
    onPreview: (String) -> Unit,
    onContinue: () -> Unit,
    onDeletePreview: () -> Unit,
    onDismissPreview: () -> Unit,
) {
    var confirmDeletePreview by remember { mutableStateOf(false) }

    BackHandler(enabled = state.previewConversationId != null) {
        onDismissPreview()
    }

    if (state.previewConversationId != null) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            PanelHeader(
                eyebrow = "Vivian / Conversations",
                title = state.previewConversationTitle.ifBlank { tr("conv.historyTitle") },
                onBack = onDismissPreview,
                onClose = onClose,
            )

            if (state.loadingPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = Accent,
                        )
                        Text(
                            text = tr("conv.loadingMsgs"),
                            style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                        )
                    }
                }
            } else if (state.previewMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("conv.emptyMsgs"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.previewMessages, key = { it.id }) { message ->
                        HistoryMessageBubble(message)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 17.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 46.dp)
                        .weight(0.4f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x1AEA4335))
                        .border(1.dp, Color(0x33EA4335), RoundedCornerShape(14.dp))
                        .clickable { confirmDeletePreview = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("delete"),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = DangerInk,
                        ),
                    )
                }
                WebButton(
                    label = tr("conv.continue"),
                    modifier = Modifier.weight(0.6f),
                    primary = true,
                    onClick = onContinue,
                )
            }
        }

        if (confirmDeletePreview) {
            AlertDialog(
                onDismissRequest = { confirmDeletePreview = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = Color(0xFFF9F7FA),
                title = {
                    Text(
                        text = tr("conv.deleteTitle"),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = Ink,
                        ),
                    )
                },
                text = {
                    Text(
                        text = tr("conv.deleteBody"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = InkSoft),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDeletePreview = false
                            onDeletePreview()
                        }
                    ) {
                        Text(tr("delete"), color = DangerInk)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeletePreview = false }) {
                        Text(tr("cancel"), color = InkSoft)
                    }
                },
            )
        }
        return
    }

    var query by remember { mutableStateOf("") }
    val filtered = remember(state.conversations, query) {
        if (query.isBlank()) {
            state.conversations
        } else {
            state.conversations.filter { it.title.contains(query, ignoreCase = true) }
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PanelHeader(
            eyebrow = "Vivian / Conversations",
            title = tr("title.conversations"),
            onBack = onBack,
            onClose = onClose,
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 17.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x80FFFFFF))
                    .border(1.dp, Color(0x26241329), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = InkSoft, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                WebTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    placeholder = tr("conv.searchPh"),
                    singleLine = true,
                    minHeight = 38.dp,
                    chrome = false,
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = when {
                        state.loadingConversations -> tr("conv.loadingList")
                        state.conversations.isEmpty() -> tr("conv.noConvs")
                        else -> tr("conv.noMatch")
                    },
                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(filtered, key = { it.id }) { conversation ->
                    ConversationRow(
                        conversation = conversation,
                        active = conversation.id == state.conversationId,
                        onClick = { onPreview(conversation.id) },
                    )
                }
                item(key = "tail") {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (state.loadingConversations) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Accent,
                            )
                        } else {
                            Text(
                                text = "Chat history · Supabase",
                                style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkFaint),
                            )
                        }
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 8.dp)) {
            WebButton(tr("menu.newChat"), modifier = Modifier.fillMaxWidth(), primary = true, onClick = onNew)
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: ConversationSummary,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) {
                    Brush.linearGradient(listOf(Color(0xFFE6DEFC), Color(0xFFD9CDFF)))
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .border(
                1.dp,
                if (active) Color(0x2E7C6AA8) else Color.Transparent,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFE0D6FF), Color(0xFFB98AD6)))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "V",
                style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 18.sp, color = Ink),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(
                text = conversation.title.ifBlank { tr("conv.untitled") },
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = Ink,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tr("conv.tapToView"),
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (active) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFC084B0))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "LIVE",
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                        color = Color.White,
                    ),
                )
            }
        }
        Text(
            text = formatConversationTime(conversation.updatedAt),
            style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkFaint),
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

private fun formatConversationTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val days = ((System.currentTimeMillis() - timestamp) / 86_400_000L).toInt()
    if (days <= 0) return "Today"
    if (days == 1) return "Yesterday"
    val formatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    return runCatching {
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(formatter)
    }.getOrDefault("")
}

@Composable
private fun HistoryMessageBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(0.88f),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        ) {
            Column(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp,
                        )
                    )
                    .background(
                        if (isUser) {
                            Brush.linearGradient(listOf(Color(0xFF8B6FA8), Color(0xFF7C6AA8)))
                        } else {
                            Brush.linearGradient(listOf(Color(0xF0FFFFFF), Color(0xEBF4EFF8)))
                        }
                    )
                    .border(
                        1.dp,
                        if (isUser) Color(0x334B3666) else BorderInkSoft,
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp,
                        ),
                    )
                    .padding(horizontal = 13.dp, vertical = 10.dp),
            ) {
                Text(
                    text = if (isUser) tr("chat.bubbleYou") else "Vivian",
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (isUser) Color(0xFFE8DEFF) else Color(0xFF7C6AA8),
                    ),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = message.text,
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = if (isUser) Color.White else Ink,
                    ),
                )
            }
        }
    }
}
