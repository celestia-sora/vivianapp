package com.celestiasora.vivian.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode

@Composable
internal fun VivianDockFrame(screen: Screen, theme: ThemeMode, onNavigate: (Screen) -> Unit, content: @Composable () -> Unit) {
    val tab = when (screen) {
        Screen.CHAT -> VivianDockTab.CHAT
        Screen.COMPANION -> VivianDockTab.COMPANION
        Screen.MENU, Screen.SETTINGS, Screen.PLUGINS -> VivianDockTab.MORE
        else -> null
    }
    val dark = theme == ThemeMode.DARK || theme == ThemeMode.SYSTEM && isSystemInDarkTheme()
    val labels = listOf(
        webCopy("Chat", "แชต", "チャット", "채팅", "聊天"),
        webCopy("Companion", "เพื่อนคู่ใจ", "コンパニオン", "컴패니언", "陪伴"),
        webCopy("More", "เพิ่มเติม", "その他", "더 보기", "更多"),
    )
    val select: (VivianDockTab) -> Unit = {
        onNavigate(when (it) {
            VivianDockTab.CHAT -> Screen.CHAT
            VivianDockTab.COMPANION -> Screen.COMPANION
            VivianDockTab.MORE -> Screen.MENU
        })
    }
    val keyboardUp = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    BoxWithConstraints(Modifier.fillMaxSize()) {
        when {
            tab == null -> content()
            maxWidth >= 720.dp -> Row(Modifier.fillMaxSize()) {
                VivianTouchDock(tab, dark, expanded = true, tabLabels = labels, onSelect = select, modifier = Modifier.statusBarsPadding())
                Box(Modifier.weight(1f)) { content() }
            }
            else -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { content() }
                if (!keyboardUp) VivianTouchDock(tab, dark, expanded = false, tabLabels = labels, onSelect = select)
            }
        }
    }
}
