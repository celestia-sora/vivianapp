package com.celestiasora.vivian.qa

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.R
import com.celestiasora.vivian.data.Attachment
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.media.ImageTools
import com.celestiasora.vivian.ui.*
import com.celestiasora.vivian.ui.theme.VivianTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Offline build only. Reuses actual Companion UI/camera without constructing an account or API client. */
class CompanionPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            val still = remember { BitmapFactory.decodeResource(resources, R.drawable.vivian_chat_avatar)?.asImageBitmap() }
            var menu by remember { mutableStateOf(false) }
            var state by remember {
                mutableStateOf(AppState(booting = false, baseUrl = "", authUrl = "", screen = Screen.COMPANION,
                    themeMode = ThemeMode.SYSTEM, conversationId = "offline-companion"))
            }
            CompositionLocalProvider(LocalUiLang provides rememberNativeAppLanguage()) {
                val warning = localCompanion(
                    "Offline preview. Nothing was sent.", "นี่คือบิลด์ทดสอบออฟไลน์ ยังไม่ได้ส่งอะไรนะ",
                    "オフラインプレビューです。何も送信されていません。", "오프라인 미리보기라 전송하지 않았어요.", "离线预览，未发送任何内容。",
                )
                VivianTheme(state.themeMode) {
                    Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
                        VivianDockFrame(state.screen, state.themeMode, { state = state.copy(screen = it) }) {
                            if (state.screen == Screen.COMPANION) {
                                CompanionNativeHost(
                                    state = state, scene = null, modelStill = still, onOpenMenu = { menu = true },
                                    actions = CompanionActions(
                                        current = { state }, input = { state = state.copy(input = it) },
                                        send = { state = state.copy(errorBanner = warning) },
                                        attachImage = { uri, accept, done -> scope.launch {
                                            val image = withContext(Dispatchers.IO) {
                                                ImageTools.prepareChatImage(this@CompanionPreviewActivity, uri)
                                            }
                                            if (image != null && accept()) {
                                                state = state.copy(attachment = Attachment(image.dataUrl, image.preview))
                                                done(true)
                                            } else done(false)
                                        } },
                                        clearAttachment = { state = state.copy(attachment = null) },
                                        clearError = { state = state.copy(errorBanner = null) },
                                        startRecording = {}, stopRecording = {}, stopRecordingToDraft = {},
                                        cancelRecording = {}, micEnabled = false, maySendLive = { true },
                                    ),
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(20.dp),
                                    contentAlignment = Alignment.Center) {
                                    TextButton(onClick = { state = state.copy(screen = Screen.COMPANION) }) {
                                        Text(localCompanion("Back to Companion", "กลับไป Companion", "Companionへ", "Companion으로", "返回 Companion"))
                                    }
                                }
                            }
                        }
                        if (menu) AlertDialog(
                            onDismissRequest = { menu = false }, title = { Text("Vivian Preview") },
                            text = { Text(warning) },
                            confirmButton = { TextButton(onClick = { menu = false }) {
                                Text(localCompanion("Close", "ปิด", "閉じる", "닫기", "关闭"))
                            } },
                        )
                    }
                }
            }
        }
    }
}
