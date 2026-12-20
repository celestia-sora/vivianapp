package com.celestiasora.vivian.qa

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.celestiasora.vivian.BuildConfig
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.ui.*
import com.celestiasora.vivian.ui.theme.VivianTheme
import java.util.concurrent.atomic.AtomicInteger

internal const val QA_ID = "com.celestiasora.vivian.syntheticqa"
internal fun allowedTarget(context: Context, allowWired: Boolean) = BuildConfig.DEBUG &&
    context.packageName == QA_ID && (Build.HARDWARE in setOf("goldfish", "ranchu") ||
    (allowWired && (Build.MODEL == "SM-S901E" || Build.MODEL.startsWith("SM-A526"))))

/** No session, no view model, no backend, and no external Intent (including Google sign-in). */
class SyntheticUiHost : ComponentActivity() {
    internal val sends = AtomicInteger()
    internal val retries = AtomicInteger()
    internal var failChat by mutableStateOf(false)
    internal val nav = AtomicInteger()
    internal val checks = AtomicInteger()
    internal val themeChanges = AtomicInteger()
    internal val external = AtomicInteger()
    internal val signIns = AtomicInteger()
    internal var checking by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!allowedTarget(this, intent.getBooleanExtra("allowQaPhone", false))) { finish(); return }
        val fixture = intent.getStringExtra("surface")
        val safeContext = object : ContextWrapper(this) {
            override fun startActivity(intent: Intent) = deny()
            override fun startActivity(intent: Intent, options: Bundle?) = deny()
            private fun deny(): Unit {
                external.incrementAndGet()
                throw ActivityNotFoundException("External intents disabled in the UI fixture.")
            }
        }
        setContent {
            var theme by remember { mutableStateOf(ThemeMode.LIGHT) }
            var language by remember { mutableStateOf("global") }
            var tab by remember { mutableStateOf(VivianDockTab.CHAT) }
            var settings by remember { mutableStateOf(false) }
            var checked by remember { mutableStateOf(false) }
            val state = AppState(booting = false, baseUrl = "https://vivian.invalid",
                authUrl = "https://auth.invalid", language = language, themeMode = theme,
                checkingUpdates = checking, lastManualCheckCurrent = checked && !checking)
            CompositionLocalProvider(LocalContext provides safeContext, LocalUiLang provides UiLang.EN) {
                VivianTheme(theme) {
                    Column(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
                        when (fixture) {
                            "gateway" -> NativeLoginScreen(state, { _, _ -> signIns.incrementAndGet() },
                                { _, _ -> }, {}, {}, {})
                            "chat" -> {
                                var input by remember { mutableStateOf("") }
                                var messages by remember { mutableStateOf(emptyList<com.celestiasora.vivian.data.ChatMessage>()) }
                                NativeChatContent(state.copy(input = input, messages = messages, conversationId = "qa-chat",
                                    lastFailedText = if (failChat) "QA bubble" else null,
                                    errorBanner = if (failChat) "Synthetic network failure" else null), {}, NativeChatActions(
                                    input = { input = it },
                                    send = {
                                        if (input.isBlank()) null else {
                                            val id = "qa-" + sends.incrementAndGet()
                                            messages = messages + com.celestiasora.vivian.data.ChatMessage(
                                                id, "user", input, "2026-01-01T00:00:00Z")
                                            input = ""
                                            id
                                        }
                                    },
                                    attach = { _, complete -> complete(false) }, startRecording = {}, stopRecording = {},
                                    cancelRecording = {}, clearAttachment = {}, retry = { retries.incrementAndGet(); failChat = false },
                                    clearError = { failChat = false }
                                ))
                            }
                            "shell" -> {
                                val screen = if (settings) Screen.SETTINGS else when (tab) {
                                    VivianDockTab.CHAT -> Screen.CHAT
                                    VivianDockTab.COMPANION -> Screen.COMPANION
                                    VivianDockTab.MORE -> Screen.MENU
                                }
                                VivianDockFrame(screen, theme, onNavigate = { target ->
                                    tab = when (target) {
                                        Screen.CHAT -> VivianDockTab.CHAT
                                        Screen.COMPANION -> VivianDockTab.COMPANION
                                        else -> VivianDockTab.MORE
                                    }
                                    settings = false
                                    nav.incrementAndGet()
                                }) {
                                    if (settings) {
                                        VivianWebSettingsHome(state, onBack = { settings = false },
                                            onOpenDrawer = {}, onThemeChange = { theme = it; themeChanges.incrementAndGet() },
                                            onReplyLanguage = { language = it }, onPlugins = {}, onStorage = {},
                                            onCheckUpdates = { checks.incrementAndGet(); checked = true; checking = true },
                                            onSaveInstructions = {}, onReset = {}, onSignOut = {})
                                    } else if (tab == VivianDockTab.MORE) {
                                        VivianWebMore(theme, {}, { settings = it == Screen.SETTINGS }, {})
                                    } else {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text("Fixture: " + tab.name)
                                        }
                                    }
                                }
                            }
                            else -> Text("Unknown fixture")
                        }
                    }
                }
            }
        }
    }
}
