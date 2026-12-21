package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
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
    var moreLaunch by remember { mutableStateOf<MorePanelLaunch?>(null) }
    var drawerSource by remember { mutableStateOf<MorePanelSource?>(null) }
    var lastPanel by remember { mutableStateOf<Screen?>(null) }
    val moreSources = remember { mutableStateMapOf<String, MorePanelSource>() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val animate = ValueAnimator.areAnimatorsEnabled()
    val launch = moreLaunch
    val reveal = remember(launch) { VivianSurfaceSpring() }
    var entered by remember(launch) { mutableStateOf(false) }
    val hasMeasuredSource = animate && launch?.source != null
    val isClosingFromMore = hasMeasuredSource && state.screen == Screen.MENU && entered && lastPanel == launch?.screen
    val hasAnchoredPanel = hasMeasuredSource && (state.screen == launch?.screen || isClosingFromMore)
    val panelRoute = if (isClosingFromMore) checkNotNull(launch).screen else state.screen
    val stillOpening by remember(reveal) { derivedStateOf { reveal.value < .94f } }
    val gatePanel = isClosingFromMore || hasAnchoredPanel && stillOpening

    fun showDrawer(source: MorePanelSource? = null) {
        drawerSource = source
        historyOpen = true
    }

    fun closePanel(fallback: Screen) {
        vm.navigate(if (launch?.screen == state.screen) Screen.MENU else fallback)
    }

    LaunchedEffect(launch, state.screen, animate) {
        if (launch == null) return@LaunchedEffect
        when (state.screen) {
            launch.screen -> {
                entered = true
                if (hasMeasuredSource) reveal.animateTo(1f)
                else reveal.snapTo(1f)
            }
            Screen.MENU -> if (entered) {
                if (hasMeasuredSource && lastPanel == launch.screen) {
                    reveal.animateTo(0f)
                }
                if (moreLaunch === launch) moreLaunch = null
            }
            Screen.CHAT, Screen.COMPANION -> if (moreLaunch === launch) moreLaunch = null
            else -> if (entered) {
                // Returning from a nested panel is not a fresh launch from More.
                reveal.snapTo(1f)
            }
        }
    }
    LaunchedEffect(historyOpen) { if (historyOpen) vm.refreshConversations() }

    LaunchedEffect(state.toast) {
        val message = state.toast ?: return@LaunchedEffect
        snackbarJob?.cancel()
        // The state-keyed effect ends when the event is consumed; its snackbar must not.
        snackbarJob = snackbarScope.launch { snackbar.showSnackbar(message) }
        vm.consumeToast()
    }

    LaunchedEffect(state.screen) {
        if (state.screen !in setOf(Screen.CHAT, Screen.COMPANION, Screen.MENU)) lastPanel = state.screen
        when (state.screen) {
            Screen.CONVERSATIONS -> vm.refreshConversations()
            Screen.STATUS -> vm.checkCloudStatus()
            else -> Unit
        }
    }

    BackHandler(enabled = state.screen != Screen.CHAT) {
        closePanel(when (state.screen) {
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
     // Preserve the actual More grid instance under its destinations: no scroll, query, or tile jump
     // when a full-height route (without a dock) opens and later retracts.
     if (state.screen == Screen.MENU || launch != null) {
        val menuActive = state.screen == Screen.MENU && !isClosingFromMore && !historyOpen
        val menuSemantics = if (menuActive) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() }
        Box(Modifier.fillMaxSize().then(menuSemantics)) {
            val landing = if (isClosingFromMore) launch?.source?.let { MoreSourceLanding(it.id, reveal) } else null
            androidx.compose.runtime.CompositionLocalProvider(LocalMoreSourceLanding provides landing) {
            VivianDockFrame(Screen.MENU, state.themeMode, { if (menuActive) vm.navigate(it) }) {
                VivianWebMore(
                    themeMode = state.themeMode,
                    onOpenDrawer = { showDrawer() },
                    onNavigate = vm::navigate,
                    onPersonality = { showPersonality = true; vm.navigate(Screen.SETTINGS) },
                    interactive = menuActive,
                    onPanelFromMore = { screen, personality, source ->
                        moreLaunch = MorePanelLaunch(screen, source, personality)
                        showPersonality = personality
                        focusManager.clearFocus()
                        keyboard?.hide()
                        vm.navigate(screen)
                    },
                    onDrawerFromMore = { showDrawer(it) },
                    onSourceMeasured = { moreSources[it.id] = it },
                )
            }
            }
        }
     }
     if (state.screen != Screen.MENU || isClosingFromMore) {
     VivianDockFrame(panelRoute, state.themeMode, { if (!gatePanel) vm.navigate(it) }) {
      Box(Modifier.fillMaxSize()) {
        if (state.screen == Screen.COMPANION) VivianCompanionHost(
            vm = vm,
            state = state,
            onOpenMenu = { showDrawer() },
            onSendFromCompanion = vm::sendFromCompanion,
            scene = background,
            onOpenCharacter = { vm.navigate(Screen.CHARACTER) },
        ) else if (state.screen == Screen.CHAT) NativeTextChat(
            vm = vm, state = state, onOpenMenu = { showDrawer() }, drawerSwipeEnabled = !historyOpen,
        )


        if (animatedDim > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = animatedDim))
                    .then(if (showPanel && !hasAnchoredPanel) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { closePanel(Screen.MENU) },
                    ) else Modifier)
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = showPanel || isClosingFromMore,
            enter = if (hasAnchoredPanel || !animate) EnterTransition.None else scaleIn(
                spring(0.7f, 500f),
                initialScale = 0.85f,
                transformOrigin = TransformOrigin(0.5f, 1f)
            ) + fadeIn(),
            exit = if (hasAnchoredPanel || !animate) ExitTransition.None else scaleOut(targetScale = 0.9f) + fadeOut(),
        ) {
            val source = launch?.source?.takeIf { hasAnchoredPanel }?.let {
                if (isClosingFromMore) moreSources[it.id] ?: it else it
            }
            val panelSemantics = if (isClosingFromMore) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier
            MorePanelMotionSurface(source, { reveal.value }, Modifier.fillMaxSize().then(panelSemantics),
                landing = if (isClosingFromMore) reveal else null) {
            when (panelRoute) {
                Screen.MENU -> Unit

                Screen.CONVERSATIONS -> VivianConversationsPanel(
                    state = state,
                    onBack = {
                        if (state.previewConversationId != null) {
                            vm.dismissPreview()
                        } else {
                            closePanel(Screen.MENU)
                        }
                    },
                    onClose = {
                        vm.dismissPreview()
                        closePanel(Screen.CHAT)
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
                        onBack = { closePanel(Screen.MENU) },
                        onClose = { closePanel(Screen.CHAT) },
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
                        onBack = { closePanel(Screen.MENU) },
                        onClose = { closePanel(Screen.CHAT) },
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
                        onBack = { closePanel(Screen.COMPANION) },
                        onClose = { closePanel(Screen.COMPANION) },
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
                        onBack = { closePanel(Screen.MENU) },
                        onClose = { closePanel(Screen.CHAT) },
                        onLanguage = vm::setLanguage,
                        onMuted = vm::setMuted,
                    )
                }

                Screen.STATUS -> PanelSurface {
                    StatusScreen(
                        state = state,
                        onBack = { closePanel(Screen.MENU) },
                        onClose = { closePanel(Screen.CHAT) },
                    )
                }

                Screen.SETTINGS -> VivianWebSettingsHome(
                    state = state,
                    onBack = { showPersonality = false; closePanel(Screen.MENU) },
                    onOpenDrawer = { showDrawer() },
                    onThemeChange = vm::setTheme,
                    onReplyLanguage = vm::setLanguage,
                    onPlugins = { vm.navigate(Screen.PLUGINS) },
                    onStorage = { vm.navigate(Screen.STATUS) },
                    onCheckUpdates = { vm.checkForUpdates(manual = true) },
                    onSaveInstructions = vm::saveInstructions,
                    onReset = vm::resetVivian,
                    onSignOut = vm::signOut,
                    openPersonality = if (isClosingFromMore) launch?.personality == true else showPersonality,
                    onNavigatePanel = vm::navigate,
                )

                Screen.PLUGINS -> NativePluginsScreen(state.token, state.themeMode, onBack = { closePanel(Screen.SETTINGS) })
                Screen.CHAT, Screen.COMPANION -> Unit
            }
            }
        }
      }
     }
     if (gatePanel) {
         // The shrinking content is still drawn but its actions and the revealed menu must not
         // receive the same touch. Keep this fence separate from the draw-only fade.
         Box(Modifier.matchParentSize().pointerInput(Unit) {
             awaitPointerEventScope {
                 while (true) awaitPointerEvent().changes.forEach { it.consume() }
             }
         })
     }
     }

     SnackbarHost(
        hostState = snackbar,
        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
     )
     NativeHistoryDrawer(visible = historyOpen, state = state, onDismiss = { historyOpen = false },
         onNavigate = vm::navigate, onNew = vm::newConversation, onOpen = vm::openConversation,
         onRefresh = vm::refreshConversations, onLoadMore = vm::loadMoreConversations,
         hasMore = state.conversationsHasMore, loadingMore = state.loadingMoreConversations, loadError = state.conversationLoadError,
         moreSource = drawerSource)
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
