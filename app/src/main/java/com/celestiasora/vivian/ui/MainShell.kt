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

    val showPanel = state.screen !in setOf(Screen.CHAT, Screen.COMPANION, Screen.MENU)
    val animatedDim by animateFloatAsState(
        targetValue = if (showPanel) 0.3f else 0f,
        animationSpec = tween(250),
        label = "shell-dim"
    )

    Box(Modifier.fillMaxSize()) {
     VivianDockFrame(state.screen, state.themeMode, vm::navigate) {
      Box(Modifier.fillMaxSize()) {
        if (state.screen == Screen.COMPANION) VivianCompanionHost(
            vm = vm,
            state = state,
            onOpenMenu = { historyOpen = true },
            onSendFromCompanion = vm::sendFromCompanion,
            scene = background,
            onOpenCharacter = { vm.navigate(Screen.CHARACTER) },
        ) else if (state.screen == Screen.CHAT) NativeTextChat(
            vm = vm, state = state, onOpenMenu = { historyOpen = true }, drawerSwipeEnabled = !historyOpen,
        )

        else if (state.screen == Screen.MENU) VivianWebMore(
            onOpenDrawer = { historyOpen = true },
            themeMode = state.themeMode,
            onNavigate = { showPersonality = false; vm.navigate(it) },
            onPersonality = { showPersonality = true; vm.navigate(Screen.SETTINGS) },
        )

        if (animatedDim > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = animatedDim))
                    .then(if (showPanel) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { vm.navigate(Screen.MENU) },
                    ) else Modifier)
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
                Screen.MENU -> Unit

                Screen.CONVERSATIONS -> VivianConversationsPanel(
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
                        onImportLocal3D = vm::importLocalAvatar3D,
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
                    onNavigatePanel = vm::navigate,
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
