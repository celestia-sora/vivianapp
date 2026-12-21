package com.celestiasora.vivian.ui

import android.content.Context
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode

private data class MoreCard(
    val id: String,
    val label: String,
    val keywords: String,
    val icon: ImageVector,
    val color: Color,
    val action: (() -> Unit)?,
)

@OptIn(ExperimentalFoundationApi::class)
@Suppress("UNUSED_PARAMETER") // retained for call-site compatibility; the web More grid has no New Chat action
@Composable
internal fun NativeMoreParity(
    themeMode: ThemeMode,
    onClose: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onNewConversation: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    onPersonality: (() -> Unit)? = null,
    onCall: (() -> Unit)? = null,
) {
    val dark = themeMode == ThemeMode.DARK || (themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    val base = if (dark) Color(0xFF19191B) else Color(0xFFFCF4F9)
    val surface = if (dark) Color(0xFF262629) else Color(0xFFFFFAFD)
    val ink = if (dark) Color(0xFFF7EEF3) else Color(0xFF2C2028)
    val subtle = ink.copy(alpha = .72f)
    val accent = if (dark) Color(0xFFF5C4DC) else Color(0xFF9B3260)
    val line = if (dark) Color(0xFF47444A) else Color(0xFFE8DBE3)
    val haptic = rememberH()
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("vivian_more", Context.MODE_PRIVATE) }
    var pinned by remember(prefs) { mutableStateOf(prefs.getStringSet("pinned", emptySet()).orEmpty().toSet()) }
    fun togglePin(id: String) {
        haptic(H.Medium)
        pinned = if (id in pinned) pinned - id else pinned + id
        prefs.edit().putStringSet("pinned", pinned.toSet()).apply()
    }

    var query by rememberSaveable { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val lang = LocalUiLang.current
    val hold = moreLabel(lang, "แตะค้างเพื่อปักหมุด", "Hold to pin", "長押しでピン留め", "길게 눌러 고정", "长按固定")
    val search = moreLabel(lang, "ค้นหา", "Search", "検索", "검색", "搜索")
    val clear = moreLabel(lang, "ล้างการค้นหา", "Clear search", "検索をクリア", "검색 지우기", "清除搜索")
    val empty = moreLabel(lang, "ไม่เจอฟีเจอร์ที่ค้นหา", "No matching features", "一致する機能がありません", "일치하는 기능이 없어요", "没有匹配的功能")
    val plugins = moreLabel(lang, "ปลั๊กอิน", "Plugins", "プラグイン", "플러그인", "插件")
    val pin = moreLabel(lang, "ปักหมุด", "Pin", "ピン留め", "고정", "固定")
    val unpin = moreLabel(lang, "เลิกปักหมุด", "Unpin", "ピン留めを解除", "고정 해제", "取消固定")
    val marked = moreLabel(lang, "ปักหมุดแล้ว", "Pinned", "ピン留め済み", "고정됨", "已固定")
    fun navigate(screen: Screen): () -> Unit = { onNavigate(screen) }

    val cards = listOf(
        MoreCard("plugins", plugins, "plugins mcp", Icons.Outlined.Extension, Color(0xFF21896B), navigate(Screen.PLUGINS)),
        MoreCard("conversations", tr("title.conversations"), "chat history", Icons.Outlined.History, Color(0xFF5650AF), navigate(Screen.CONVERSATIONS)),
        MoreCard("memories", tr("title.memories"), "memories", Icons.Outlined.Psychology, Color(0xFF7448A2), navigate(Screen.MEMORY)),
        MoreCard("character", tr("title.character"), "character model expression pose", Icons.Outlined.Checkroom, Color(0xFF9B3260), navigate(Screen.CHARACTER)),
        MoreCard("scenes", tr("title.scenes"), "scenes background", Icons.Outlined.Image, Color(0xFF386FAC), navigate(Screen.SCENES)),
        MoreCard("voice", tr("title.voice"), "voice speech language", Icons.AutoMirrored.Outlined.VolumeUp, Color(0xFFBA612A), navigate(Screen.VOICE)),
        MoreCard("status", tr("title.status"), "plan quota storage", Icons.Outlined.Cloud, Color(0xFF487958), navigate(Screen.STATUS)),
        MoreCard("personality", moreLabel(lang, "ปรับนิสัย Vivian", "Personality", "性格設定", "성격 설정", "个性设置"),
            "customize personality instructions", Icons.Outlined.Tune, Color(0xFF7448A2), onPersonality ?: navigate(Screen.SETTINGS)),
        MoreCard("call", moreLabel(lang, "โทรหา Vivian", "Call Vivian", "Vivian に電話", "Vivian에게 전화", "呼叫 Vivian"),
            "call live", Icons.Outlined.Phone, Color(0xFF9B3260), onCall),
    )
    val needle = query.trim()
    val filtered = cards.filter { it.label.contains(needle, ignoreCase = true) || it.keywords.contains(needle, ignoreCase = true) }
        .sortedBy { when { it.id == "plugins" -> 0; it.id in pinned -> 1; else -> 2 } }

    Column(Modifier.fillMaxSize().background(base).statusBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MoreRoundButton(
                Icons.Outlined.Menu, moreLabel(lang, "เปิดเมนู", "Open menu", "メニューを開く", "메뉴 열기", "打开菜单"),
                surface, ink, line,
            ) { haptic(H.Light); (onOpenDrawer ?: onClose)() }
            Text(hold, color = subtle, fontSize = 16.sp)
            MoreRoundButton(Icons.Outlined.Settings, tr("title.settings"), surface, ink, line) {
                haptic(H.Light)
                onNavigate(Screen.SETTINGS)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(155.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (filtered.isEmpty()) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Text(empty, color = subtle, modifier = Modifier.padding(vertical = 12.dp))
            }
            items(filtered, key = { it.id }) { card ->
                val canPin = card.id != "plugins" && card.action != null
                val isPinned = canPin && card.id in pinned
                val iconTint = if (dark) card.color.copy(alpha = .92f) else card.color
                val cardPress = rememberVivianControlPress(card.action != null)
                Surface(
                    modifier = Modifier.animateItem(placementSpec = spring()).then(cardPress.visual).clip(RoundedCornerShape(24.dp))
                        .semantics { if (isPinned) stateDescription = marked }
                        .onPreviewKeyEvent { event ->
                            if (canPin && event.type == KeyEventType.KeyDown && event.key == Key.P &&
                                !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
                                // Android reports repeat KeyDowns; holding the keyboard shortcut is still one action.
                                if (event.nativeKeyEvent.repeatCount == 0) togglePin(card.id)
                                true
                            } else false
                        }
                        .combinedClickable(
                            interactionSource = cardPress.interactions, indication = null,
                            enabled = card.action != null,
                            role = Role.Button,
                            onLongClickLabel = if (!canPin) null else if (isPinned) unpin else pin,
                            onLongClick = if (canPin) ({ cardPress.bounce(); togglePin(card.id) }) else null,
                            hapticFeedbackEnabled = false,
                            onClick = { cardPress.bounce(); haptic(H.Light); card.action?.invoke() },
                        ),
                    color = surface,
                    contentColor = if (card.action == null) subtle else ink,
                    border = BorderStroke(1.dp, if (isPinned) accent.copy(alpha = .48f) else line),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        Modifier.fillMaxWidth().height(110.dp).padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(card.label, modifier = Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 2)
                            if (isPinned) Icon(Icons.Outlined.PushPin, null, Modifier.size(15.dp), tint = accent)
                        }
                        Icon(card.icon, null, Modifier.size(23.dp), tint = if (card.action == null) subtle else iconTint)
                    }
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                .padding(horizontal = 18.dp, vertical = 8.dp).focusRequester(searchFocus),
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = subtle) },
            placeholder = { Text(search, color = subtle) },
            trailingIcon = if (query.isNotEmpty()) ({
                SpringIconButton(onClick = { haptic(H.Light); query = ""; searchFocus.requestFocus() }) {
                    Icon(Icons.Outlined.Close, clear, tint = ink)
                }
            }) else null,
            singleLine = true,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ink, unfocusedTextColor = ink,
                focusedContainerColor = surface, unfocusedContainerColor = surface,
                focusedBorderColor = accent, unfocusedBorderColor = line, cursorColor = accent,
            ),
        )
    }
}

@Composable
private fun MoreRoundButton(icon: ImageVector, label: String, surface: Color, ink: Color, line: Color, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = surface, border = BorderStroke(1.dp, line)) {
        SpringIconButton(onClick = onClick, modifier = Modifier.size(49.dp)) {
            Icon(icon, label, modifier = Modifier.size(23.dp), tint = ink)
        }
    }
}

private fun moreLabel(lang: UiLang, th: String, en: String, ja: String, ko: String, zh: String): String = when (lang) {
    UiLang.TH -> th
    UiLang.EN -> en
    UiLang.JA -> ja
    UiLang.KO -> ko
    UiLang.ZH -> zh
}
