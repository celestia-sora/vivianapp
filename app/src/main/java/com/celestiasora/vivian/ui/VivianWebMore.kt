package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode
import kotlinx.coroutines.delay

internal data class WebMoreEntry(val id: String, val text: String, val keywords: String)
internal fun webMoreVisible(entries: List<WebMoreEntry>, query: String, pinned: Set<String>): List<WebMoreEntry> {
    val needle = query.trim()
    return entries.filter { it.text.contains(needle, ignoreCase = true) || it.keywords.contains(needle, ignoreCase = true) }
        .sortedBy { when { it.id == "plugins" -> 0; it.id in pinned -> 1; else -> 2 } }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun VivianWebMore(
    themeMode: ThemeMode,
    onOpenDrawer: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onPersonality: () -> Unit,
    onCall: (() -> Unit)? = null,
) {
    val palette = webMobilePalette(themeMode)
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("vivian_more", Context.MODE_PRIVATE) }
    var pinned by remember(preferences) { mutableStateOf(preferences.getStringSet("pinned", emptySet()).orEmpty().toSet()) }
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }
    var afterPress by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun finishPress(press: VivianControlPress, action: () -> Unit) {
        if (afterPress != null) return
        press.activate()
        // On a fast tap the destination replaces More before its down-state can draw.
        // Keep just the source visible for one short release beat, unless animation is off.
        if (ValueAnimator.areAnimatorsEnabled()) afterPress = action else action()
    }
    LaunchedEffect(afterPress) {
        val action = afterPress ?: return@LaunchedEffect
        delay(64)
        afterPress = null
        action()
    }

    fun togglePin(id: String) {
        pinned = if (id in pinned) pinned - id else pinned + id
        preferences.edit().putStringSet("pinned", pinned.toSet()).apply()
    }

    val labels = listOf(
        WebMoreEntry("plugins", webCopy("Plugins", "ปลั๊กอิน", "プラグイン", "플러그인", "插件"), "plugins mcp"),
        WebMoreEntry("conversations", tr("title.conversations"), "chat history"),
        WebMoreEntry("memories", tr("title.memories"), "memories"),
        WebMoreEntry("character", tr("title.character"), "character model expression pose"),
        WebMoreEntry("scenes", tr("title.scenes"), "scenes background"),
        WebMoreEntry("voice", tr("title.voice"), "voice speech language"),
        WebMoreEntry("status", tr("title.status"), "plan quota storage"),
        WebMoreEntry("personality", webCopy("Personality", "ปรับนิสัย Vivian", "性格設定", "성격 설정", "个性设置"), "customize personality instructions"),
    ) + if (onCall == null) emptyList() else listOf(WebMoreEntry("call",
        webCopy("Call Vivian", "โทรหา Vivian", "Vivian に電話", "Vivian에게 전화", "呼叫 Vivian"), "call live"))
    val icons = mapOf("plugins" to WebGlyph.Plugin, "conversations" to WebGlyph.History, "memories" to WebGlyph.Brain,
        "character" to WebGlyph.Shirt, "scenes" to WebGlyph.Image, "voice" to WebGlyph.Voice,
        "status" to WebGlyph.Cloud, "personality" to WebGlyph.Tune, "call" to WebGlyph.Phone)
    val screens = mapOf("plugins" to Screen.PLUGINS, "conversations" to Screen.CONVERSATIONS, "memories" to Screen.MEMORY,
        "character" to Screen.CHARACTER, "scenes" to Screen.SCENES, "voice" to Screen.VOICE, "status" to Screen.STATUS)
    fun activate(id: String) {
        when (id) {
            "personality" -> onPersonality()
            "call" -> onCall?.invoke()
            else -> onNavigate(screens.getValue(id))
        }
    }
    val cards = webMoreVisible(labels, query, pinned)
    val hold = webCopy("Hold to pin", "แตะค้างเพื่อปักหมุด", "長押しでピン留め", "길게 눌러 고정", "长按固定")
    val menu = webCopy("Open menu", "เปิดเมนู", "メニューを開く", "메뉴 열기", "打开菜单")
    val marked = webCopy("Pinned", "ปักหมุดแล้ว", "ピン留め済み", "고정됨", "已固定")
    val pin = webCopy("Pin", "ปักหมุด", "ピン留め", "고정", "固定")
    val unpin = webCopy("Unpin", "เลิกปักหมุด", "ピン留めを解除", "고정 해제", "取消固定")
    val search = webCopy("Search", "ค้นหา", "検索", "검색", "搜索")
    val clear = webCopy("Clear search", "ล้างการค้นหา", "検索をクリア", "검색 지우기", "清除搜索")
    val noResults = webCopy("No matching features", "ไม่เจอฟีเจอร์ที่ค้นหา", "一致する機能がありません", "일치하는 기능이 없어요", "没有匹配的功能")

    Column(Modifier.fillMaxSize().background(palette.bg).statusBarsPadding().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.widthIn(max = 800.dp).fillMaxWidth()) {
            WebMobileHeader(hold, palette,
                leading = { MoreRoundControl(WebGlyph.Menu, menu, palette, afterPress == null) { press ->
                    finishPress(press, onOpenDrawer)
                } },
                trailing = { MoreRoundControl(WebGlyph.Settings, tr("title.settings"), palette, afterPress == null) { press ->
                    finishPress(press) { onNavigate(Screen.SETTINGS) }
                } },
                quiet = true)
        }
        Box(Modifier.weight(1f).widthIn(max = 800.dp).fillMaxWidth()) {
            LazyVerticalGrid(columns = GridCells.Adaptive(152.dp), modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(17.dp), verticalArrangement = Arrangement.spacedBy(17.dp)) {

                items(cards, key = { it.id }) { card ->
                    val canPin = card.id != "plugins"
                    val pinnedCard = canPin && card.id in pinned
                    val shape = RoundedCornerShape(23.dp)
                    val press = rememberVivianControlPress(scaleUp = 1.055f)
                    fun holdPin() {
                        if (!canPin || afterPress != null) return
                        press.activate(HapticFeedbackType.LongPress)
                        togglePin(card.id)
                    }
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 102.dp)
                            .onPreviewKeyEvent { event ->
                                if (canPin && afterPress == null && event.type == KeyEventType.KeyDown && event.key == Key.P &&
                                    !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
                                    if (event.nativeKeyEvent.repeatCount == 0) holdPin()
                                    true
                                } else false
                            }
                            .combinedClickable(
                                interactionSource = press.interactions, indication = null, enabled = afterPress == null,
                                role = Role.Button, onClick = { finishPress(press) { activate(card.id) } },
                                onLongClick = if (canPin) ::holdPin else null,
                                onLongClickLabel = if (!canPin) null else if (pinnedCard) unpin else pin,
                                hapticFeedbackEnabled = false,
                            )
                            .semantics { if (pinnedCard) stateDescription = marked }
                            .testTag("vivian-more-${card.id}"),
                        propagateMinConstraints = true,
                    ) {
                        Column(
                            press.visual.fillMaxWidth()
                                .shadow(if (palette.dark) 0.dp else 2.dp, shape).clip(shape).background(palette.surface)
                                .border(1.dp, if (pinnedCard) palette.accent else palette.border, shape)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            Text(card.text, style = webType(16, palette.fg, FontWeight.Medium), maxLines = 2)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                                Box(Modifier.size(34.dp).background(if (card.id == "plugins") Color(0xFFC9F1E4) else palette.highlight,
                                    RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                                    WebIcon(icons.getValue(card.id), if (card.id == "plugins") Color(0xFF156E55) else palette.accent,
                                        Modifier.size(20.dp))
                                }
                                if (pinnedCard) WebIcon(WebGlyph.Pin, palette.accent, Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
            if (cards.isEmpty()) {
                Text(noResults, Modifier.fillMaxWidth().padding(top = 34.dp, bottom = 14.dp)
                    .testTag("vivian-more-empty"), style = webType(15, palette.muted), textAlign = TextAlign.Center)
            }
        }
        val pill = Modifier.widthIn(max = 800.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 4.dp)
        Row(pill.heightIn(min = 52.dp).shadow(if (palette.dark) 0.dp else 2.dp, CircleShape).clip(CircleShape)
            .background(palette.surface).border(if (searchFocused) 2.dp else 1.dp, if (searchFocused) palette.accent else palette.border, CircleShape)
            .padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { WebIcon(WebGlyph.Search, palette.muted) }
            val align = if (searchFocused) TextAlign.Start else TextAlign.Center
            BasicTextField(query, { query = it }, Modifier.weight(1f).focusRequester(focusRequester)
                .onFocusChanged { searchFocused = it.isFocused }.testTag("vivian-more-search")
                .semantics { contentDescription = search },
                singleLine = true, textStyle = webType(16, palette.fg).copy(textAlign = align), cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                decorationBox = { field ->
                    Box {
                        if (query.isEmpty()) Text(search, Modifier.fillMaxWidth(), style = webType(16, palette.muted), textAlign = align)
                        field()
                    }
                })
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (query.isNotBlank()) {
                    val press = rememberVivianControlPress()
                    Box(
                        Modifier.fillMaxSize().testTag("vivian-more-clear").semantics { contentDescription = clear }
                            .clickable(press.interactions, indication = null, enabled = afterPress == null, role = Role.Button) {
                                val oldQuery = query
                                finishPress(press) {
                                    if (query == oldQuery) query = ""
                                    if (!searchFocused) focusRequester.requestFocus()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        WebIcon(WebGlyph.Close, palette.fg, press.visual.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreRoundControl(
    glyph: WebGlyph, label: String, palette: WebMobilePalette, enabled: Boolean,
    action: (VivianControlPress) -> Unit,
) {
    val press = rememberVivianControlPress()
    Box(
        Modifier.size(48.dp).semantics { contentDescription = label }
            .clickable(press.interactions, indication = null, enabled = enabled, role = Role.Button) { action(press) },
        contentAlignment = Alignment.Center,
    ) {
        Box(press.visual.matchParentSize().shadow(if (palette.dark) 0.dp else 2.dp, CircleShape)
            .clip(CircleShape).background(palette.surface).border(1.dp, palette.border, CircleShape),
            contentAlignment = Alignment.Center) {
            WebIcon(glyph, palette.fg)
        }
    }
}
