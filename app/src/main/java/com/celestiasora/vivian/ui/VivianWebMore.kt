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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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

internal data class MoreSections(
    val plugins: WebMoreEntry?,
    val pinned: List<WebMoreEntry>,
    val customize: List<WebMoreEntry>,
    val account: List<WebMoreEntry>,
)

private val customizationIds = setOf("character", "scenes", "voice", "personality")

internal fun moreSections(entries: List<WebMoreEntry>, pinned: Set<String>): MoreSections {
    val (promoted, rest) = entries.filterNot { it.id == "plugins" }.partition { it.id in pinned }
    val (customize, account) = rest.partition { it.id in customizationIds }
    return MoreSections(entries.firstOrNull { it.id == "plugins" }, promoted, customize, account)
}

internal fun moreColumnCount(availableWidthDp: Float, fontScale: Float, isWide: Boolean): Int {
    val minCell = 136f * fontScale.coerceAtLeast(1f)
    return ((availableWidthDp + 12f) / (minCell + 12f)).toInt().coerceIn(1, if (isWide) 4 else 2)
}

private val moreIcons = mapOf(
    "plugins" to WebGlyph.Plugin, "conversations" to WebGlyph.History, "memories" to WebGlyph.Brain,
    "character" to WebGlyph.Shirt, "scenes" to WebGlyph.Image, "voice" to WebGlyph.Voice,
    "status" to WebGlyph.Cloud, "personality" to WebGlyph.Tune, "call" to WebGlyph.Phone,
)
private val moreScreens = mapOf(
    "plugins" to Screen.PLUGINS, "conversations" to Screen.CONVERSATIONS, "memories" to Screen.MEMORY,
    "character" to Screen.CHARACTER, "scenes" to Screen.SCENES, "voice" to Screen.VOICE, "status" to Screen.STATUS,
)

private enum class ShortcutLook { FEATURE, TILE, ROW }

@Composable
internal fun VivianWebMore(
    themeMode: ThemeMode,
    onOpenDrawer: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onPersonality: () -> Unit,
    onCall: (() -> Unit)? = null,
    interactive: Boolean = true,
    onPanelFromMore: ((Screen, Boolean, MorePanelSource?) -> Unit)? = null,
    onDrawerFromMore: ((MorePanelSource?) -> Unit)? = null,
    onSourceMeasured: ((MorePanelSource) -> Unit)? = null,
) {
    val palette = webMobilePalette(themeMode)
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("vivian_more", Context.MODE_PRIVATE) }
    var pinned by remember(preferences) { mutableStateOf(preferences.getStringSet("pinned", emptySet()).orEmpty().toSet()) }
    var query by rememberSaveable { mutableStateOf("") }
    var afterPress by remember { mutableStateOf<(() -> Unit)?>(null) }
    val enabled = interactive && afterPress == null
    val sources = remember { mutableMapOf<String, MorePanelSource>() }
    fun recordSource(source: MorePanelSource) {
        sources[source.id] = source
        onSourceMeasured?.invoke(source)
    }
    fun finishPress(press: VivianControlPress, action: () -> Unit) {
        if (!enabled) return
        press.activate()
        // Show just the tapped control's release beat before its destination replaces it.
        if (ValueAnimator.areAnimatorsEnabled()) afterPress = action else action()
    }
    LaunchedEffect(afterPress) {
        val action = afterPress ?: return@LaunchedEffect
        delay(64)
        afterPress = null
        action()
    }

    fun togglePin(id: String) {
        if (!enabled) return
        pinned = if (id in pinned) pinned - id else pinned + id
        preferences.edit().putStringSet("pinned", pinned.toSet()).apply()
    }

    val labels = listOf(
        WebMoreEntry("plugins", webCopy("Plugins", "ปลั๊กอิน", "プラグイン", "플러그인", "插件"), "connected apps tools plugins mcp"),
        WebMoreEntry("conversations", tr("title.conversations"), "chat history"),
        WebMoreEntry("memories", tr("title.memories"), "memories"),
        WebMoreEntry("character", tr("title.character"), "character model expression pose 3d live2d"),
        WebMoreEntry("scenes", tr("title.scenes"), "scenes background wallpaper"),
        WebMoreEntry("voice", tr("title.voice"), "voice speech language"),
        WebMoreEntry("status", tr("title.status"), "status plan quota storage"),
        WebMoreEntry("personality", webCopy("Personality", "นิสัยของ Vivian", "話し方", "말투", "对话风格"), "customize personality instructions"),
    ) + if (onCall == null) emptyList() else listOf(
        WebMoreEntry("call", webCopy("Call Vivian", "โทรหา Vivian", "Vivian に通話", "Vivian에게 통화", "呼叫 Vivian"), "call live"),
    )
    fun finishPanel(press: VivianControlPress, id: String, screen: Screen, personality: Boolean = false) {
        if (!enabled) return
        val launch = onPanelFromMore
        if (launch == null) {
            finishPress(press) { if (personality) onPersonality() else onNavigate(screen) }
        } else {
            // The source-to-panel transition is the release motion; do not add a second pause.
            press.activate()
            launch(screen, personality, sources[id])
        }
    }

    fun openShortcut(id: String, press: VivianControlPress) {
        when (id) {
            "personality" -> finishPanel(press, id, Screen.SETTINGS, personality = true)
            "call" -> finishPress(press) { onCall?.invoke() }
            else -> finishPanel(press, id, moreScreens.getValue(id))
        }
    }

    val sections = moreSections(labels, pinned)
    val needle = query.trim()
    val results = if (needle.isEmpty()) emptyList() else webMoreVisible(labels, needle, pinned)
    val hold = webCopy("Hold to pin", "กดค้างเพื่อปักหมุด", "長押しでピン留め", "길게 눌러 고정", "长按置顶")
    val menu = webCopy("Open menu", "เปิดเมนู", "メニューを開く", "메뉴 열기", "打开菜单")
    val pinnedLabel = webCopy("Pinned", "ปักหมุดแล้ว", "ピン留め済み", "고정됨", "已置顶")
    val pinLabel = webCopy("Pin", "ปักหมุด", "ピン留め", "고정", "置顶")
    val unpinLabel = webCopy("Unpin", "เลิกปักหมุด", "ピン留めを外す", "고정 해제", "取消置顶")
    val appsHint = webCopy("Connected apps & tools", "แอปและเครื่องมือที่เชื่อมได้", "連携アプリとツール", "연결 앱 및 도구", "连接应用与工具")
    val pinnedSection = webCopy("Pinned shortcuts", "ทางลัดที่ปักไว้", "ピン留めした項目", "고정한 바로가기", "置顶快捷方式")
    val customizeSection = webCopy("Customize Vivian", "ปรับสไตล์ Vivian", "Vivian をカスタマイズ", "Vivian 꾸미기", "自定义 Vivian")
    val accountSection = webCopy("Activity & account", "แชตและบัญชี", "履歴とアカウント", "활동 및 계정", "活动与账户")
    val resultsSection = webCopy("Search results", "ผลการค้นหา", "検索結果", "검색 결과", "搜索结果")
    val noResults = webCopy("No matching features", "ไม่เจอเมนูที่ตรงกัน", "一致する項目がありません", "일치하는 메뉴 없음", "没有匹配的功能")
    val noResultsHint = webCopy("Try another name", "ลองค้นด้วยคำอื่นดูนะ", "別の名前で検索してみて", "다른 이름으로 찾아보세요", "试试换个名称")

    @Composable
    fun Shortcut(entry: WebMoreEntry, look: ShortcutLook) {
        val isPinned = entry.id != "plugins" && entry.id in pinned
        MoreShortcut(
            entry = entry,
            look = look,
            palette = palette,
            enabled = enabled,
            pinned = isPinned,
            pinLabel = if (entry.id == "plugins") null else if (isPinned) unpinLabel else pinLabel,
            pinnedLabel = pinnedLabel,
            subtitle = if (look == ShortcutLook.FEATURE) appsHint else null,
            onActivate = { openShortcut(entry.id, it) },
            onSourceMeasured = ::recordSource,
            onPin = { togglePin(entry.id) },
        )
    }

    val grid = rememberLazyGridState()
    var lastNeedle by remember { mutableStateOf(needle) }
    LaunchedEffect(needle) {
        if (lastNeedle != needle) {
            lastNeedle = needle
            if (needle.isEmpty() || results.isNotEmpty()) grid.scrollToItem(0)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(palette.bg).statusBarsPadding().imePadding()) {
        val wide = maxWidth >= 604.dp
        val gutter = if (wide) 28.dp else 17.dp
        val bodyWidth = minOf(maxWidth, 888.dp)
        val columns = moreColumnCount((bodyWidth - gutter * 2).value, LocalDensity.current.fontScale, wide)
        Column(Modifier.align(Alignment.TopCenter).width(bodyWidth).fillMaxHeight()) {
            Row(
                Modifier.fillMaxWidth().padding(start = gutter, top = 8.dp, end = gutter, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MoreRoundControl(WebGlyph.Menu, menu, "vivian-more-drawer", palette, enabled,
                    onSourceMeasured = ::recordSource) { press ->
                    if (onDrawerFromMore == null) finishPress(press, onOpenDrawer)
                    else if (enabled) {
                        press.activate()
                        onDrawerFromMore(sources["vivian-more-drawer"])
                    }
                }
                Text(tr("title.menu"), Modifier.weight(1f).semantics { heading() },
                    style = webType(27, palette.fg, FontWeight.SemiBold))
                MoreRoundControl(WebGlyph.Settings, tr("title.settings"), "vivian-more-settings", palette, enabled,
                    onSourceMeasured = ::recordSource) {
                    finishPanel(it, "vivian-more-settings", Screen.SETTINGS)
                }
            }

            // Keep the phone's search next to the thumb/dock; wide layouts have room for it by the title.
            if (wide) MoreSearch(query, { query = it }, palette, enabled, interactive,
                Modifier.padding(start = gutter, end = gutter, bottom = 2.dp).widthIn(max = 380.dp), ::finishPress)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (needle.isNotEmpty() && results.isEmpty()) {
                    Column(
                        Modifier.align(Alignment.TopCenter).padding(horizontal = gutter, vertical = 38.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(42.dp).background(palette.highlight, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center) { WebIcon(WebGlyph.Search, palette.accent, Modifier.size(20.dp)) }
                        Text(noResults, Modifier.testTag("vivian-more-empty").padding(top = 6.dp),
                            textAlign = TextAlign.Center, style = webType(17, palette.fg, FontWeight.SemiBold))
                        Text(noResultsHint, textAlign = TextAlign.Center, style = webType(14, palette.muted))
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns), state = grid, modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = gutter, vertical = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (needle.isNotEmpty()) {
                        if (results.isNotEmpty()) {
                            item("search-heading", span = { GridItemSpan(maxLineSpan) }) {
                                MoreHeading(resultsSection, null, palette)
                            }
                            items(results, key = { it.id }, span = {
                                GridItemSpan(if (maxLineSpan == 4) 2 else maxLineSpan)
                            }) { Shortcut(it, ShortcutLook.ROW) }
                        }
                    } else {
                        sections.plugins?.let { plugin ->
                            item(plugin.id, span = { GridItemSpan(maxLineSpan) }) {
                                Shortcut(plugin, ShortcutLook.FEATURE)
                            }
                        }
                        if (sections.pinned.isNotEmpty()) {
                            item("pinned-heading", span = { GridItemSpan(maxLineSpan) }) {
                                MoreHeading(pinnedSection, hold, palette)
                            }
                            items(sections.pinned, key = { it.id }) {
                                Shortcut(it, if (columns == 1) ShortcutLook.ROW else ShortcutLook.TILE)
                            }
                        }
                        if (sections.customize.isNotEmpty()) {
                            item("customize-heading", span = { GridItemSpan(maxLineSpan) }) {
                                MoreHeading(customizeSection, if (sections.pinned.isEmpty()) hold else null, palette)
                            }
                            items(sections.customize, key = { it.id }) {
                                Shortcut(it, if (columns == 1) ShortcutLook.ROW else ShortcutLook.TILE)
                            }
                        }
                        if (sections.account.isNotEmpty()) {
                            item("account-heading", span = { GridItemSpan(maxLineSpan) }) {
                                MoreHeading(accountSection, null, palette)
                            }
                            items(sections.account, key = { it.id }, span = {
                                GridItemSpan(if (wide && maxLineSpan == 4) 2 else maxLineSpan)
                            }) { Shortcut(it, ShortcutLook.ROW) }
                        }
                    }
                }
            }

            if (!wide) MoreSearch(query, { query = it }, palette, enabled, interactive,
                Modifier.padding(start = gutter, end = gutter, top = 4.dp, bottom = 7.dp), ::finishPress)
        }
    }
}

@Composable
private fun MoreHeading(title: String, endHint: String?, palette: WebMobilePalette) {
    Row(
        Modifier.fillMaxWidth().padding(start = 2.dp, top = 6.dp, end = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = webType(17, palette.fg, FontWeight.SemiBold))
        if (endHint != null) Text(endHint, Modifier.weight(.63f), textAlign = TextAlign.End, style = webType(12, palette.muted))
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MoreShortcut(
    entry: WebMoreEntry,
    look: ShortcutLook,
    palette: WebMobilePalette,
    enabled: Boolean,
    pinned: Boolean,
    pinLabel: String?,
    pinnedLabel: String,
    subtitle: String?,
    onActivate: (VivianControlPress) -> Unit,
    onSourceMeasured: (MorePanelSource) -> Unit,
    onPin: () -> Unit,
) {
    val press = rememberVivianControlPress(scaleUp = if (look == ShortcutLook.TILE) 1.055f else 1.032f)
    var focused by remember { mutableStateOf(false) }
    fun holdPin() {
        if (pinLabel == null || !enabled) return
        press.activate(HapticFeedbackType.LongPress)
        onPin()
    }
    val corner = when (look) {
        ShortcutLook.FEATURE -> 24.dp
        ShortcutLook.TILE -> 20.dp
        ShortcutLook.ROW -> 16.dp
    }
    val shape = RoundedCornerShape(corner)
    val radiusPx = with(LocalDensity.current) { corner.toPx() }
    val fill = if (look == ShortcutLook.TILE && pinned) palette.subtle else palette.surface
    val cardHeight = when (look) {
        ShortcutLook.FEATURE -> 76.dp
        ShortcutLook.TILE -> 90.dp
        ShortcutLook.ROW -> 54.dp
    }
    val featured = look == ShortcutLook.FEATURE
    val outline = if (pinned || focused) palette.accent else palette.border
    Box(
        Modifier.fillMaxWidth().heightIn(min = cardHeight)
            .onGloballyPositioned { it.morePanelSource(entry.id, radiusPx, fill)?.let(onSourceMeasured) }
            .onPreviewKeyEvent { event ->
                if (pinLabel != null && enabled && event.type == KeyEventType.KeyDown && event.key == Key.P &&
                    !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed) {
                    if (event.nativeKeyEvent.repeatCount == 0) holdPin()
                    true
                } else false
            }
            .onFocusChanged { focused = it.isFocused }
            .combinedClickable(
                interactionSource = press.interactions, indication = null, enabled = enabled,
                role = Role.Button, onClick = { onActivate(press) },
                onLongClick = if (pinLabel != null) ::holdPin else null, onLongClickLabel = pinLabel,
                hapticFeedbackEnabled = false,
            )
            .semantics { if (pinned) stateDescription = pinnedLabel }
            .testTag("vivian-more-" + entry.id),
        propagateMinConstraints = true,
    ) {
        val surface = press.visual.sourceLanding(entry.id).fillMaxWidth().background(fill, shape).border(if (focused) 2.dp else 1.dp, outline, shape)
        if (look == ShortcutLook.TILE) {
            Column(surface.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MoreGlyph(entry.id, palette, 31)
                    if (pinned) WebIcon(WebGlyph.Pin, palette.accent, Modifier.size(14.dp))
                }
                Text(entry.text, style = webType(16, palette.fg, FontWeight.Medium))
            }
        } else {
            Row(
                surface.padding(horizontal = if (featured) 14.dp else 11.dp, vertical = if (featured) 12.dp else 9.dp),
                horizontalArrangement = Arrangement.spacedBy(if (featured) 12.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MoreGlyph(entry.id, palette, if (featured) 44 else 30)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(entry.text, style = webType(if (featured) 18 else 16, palette.fg, FontWeight.SemiBold))
                    // The destination already announces "Plugins"; retain the descriptive visual subhead without
                    // turning its button name into two separately spoken labels.
                    if (subtitle != null) Text(subtitle, Modifier.clearAndSetSemantics {}, style = webType(14, palette.muted))
                }
                if (pinned) WebIcon(WebGlyph.Pin, palette.accent, Modifier.size(14.dp))
                WebIcon(WebGlyph.Chevron, palette.muted, Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun MoreGlyph(id: String, palette: WebMobilePalette, size: Int) {
    val plugin = id == "plugins"
    val fill = when {
        !plugin -> palette.highlight
        palette.dark -> Color(0xFF263E37)
        else -> Color(0xFFD4EFE6)
    }
    val ink = when {
        !plugin -> palette.accent
        palette.dark -> Color(0xFFAAE3CF)
        else -> Color(0xFF15664F)
    }
    Box(Modifier.size(size.dp).background(fill, RoundedCornerShape((size / 3).dp)), contentAlignment = Alignment.Center) {
        WebIcon(moreIcons.getValue(id), ink, Modifier.size(if (size > 34) 23.dp else 17.dp))
    }
}

@Composable
private fun MoreSearch(
    query: String,
    onQuery: (String) -> Unit,
    palette: WebMobilePalette,
    enabled: Boolean,
    editing: Boolean,
    modifier: Modifier,
    finishPress: (VivianControlPress, () -> Unit) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }
    val latestQuery by rememberUpdatedState(query)
    val search = webCopy("Search", "ค้นหา", "検索", "검색", "搜索")
    val clear = webCopy("Clear search", "ล้างการค้นหา", "検索をクリア", "검색 지우기", "清除搜索")
    Row(
        modifier.fillMaxWidth().heightIn(min = 51.dp).clip(CircleShape)
            .background(palette.surface).border(if (searchFocused) 2.dp else 1.dp,
                if (searchFocused) palette.accent else palette.border, CircleShape).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(42.dp).height(48.dp), contentAlignment = Alignment.Center) {
            WebIcon(WebGlyph.Search, palette.muted, Modifier.size(20.dp))
        }
        BasicTextField(
            value = query, onValueChange = onQuery,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).focusRequester(focusRequester)
                .onFocusChanged { searchFocused = it.isFocused }.testTag("vivian-more-search")
                .semantics { contentDescription = search },
            singleLine = true, enabled = editing, textStyle = webType(16, palette.fg), cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text(search, Modifier.fillMaxWidth().clearAndSetSemantics {},
                        style = webType(16, palette.muted))
                    field()
                }
            },
        )
        if (query.isNotEmpty()) {
            MoreRoundControl(WebGlyph.Close, clear, "vivian-more-clear", palette, enabled, framed = false) { press ->
                finishPress(press) {
                    if (latestQuery == query) onQuery("")
                    if (!searchFocused) focusRequester.requestFocus()
                }
            }
        } else Spacer(Modifier.width(15.dp))
    }
}

@Composable
private fun MoreRoundControl(
    glyph: WebGlyph,
    label: String,
    tag: String,
    palette: WebMobilePalette,
    enabled: Boolean,
    framed: Boolean = true,
    onSourceMeasured: ((MorePanelSource) -> Unit)? = null,
    action: (VivianControlPress) -> Unit,
) {
    val press = rememberVivianControlPress()
    var focused by remember { mutableStateOf(false) }
    val radius = with(LocalDensity.current) { 24.dp.toPx() }
    val measure = if (onSourceMeasured == null) Modifier else Modifier.onGloballyPositioned {
        it.morePanelSource(tag, radius, palette.surface)?.let(onSourceMeasured)
    }
    Box(
        Modifier.size(48.dp).then(measure).semantics { contentDescription = label }.testTag(tag).onFocusChanged { focused = it.isFocused }
            .clickable(press.interactions, indication = null, enabled = enabled, role = Role.Button) { action(press) },
        contentAlignment = Alignment.Center,
    ) {
        val styling = when {
            framed -> Modifier.background(palette.surface, CircleShape).border(
                if (focused) 2.dp else 1.dp, if (focused) palette.accent else palette.border, CircleShape,
            )
            focused -> Modifier.border(2.dp, palette.accent, CircleShape)
            else -> Modifier
        }
        Box(press.visual.sourceLanding(tag).matchParentSize().then(styling), contentAlignment = Alignment.Center) {
            WebIcon(glyph, palette.fg, Modifier.size(if (framed) 22.dp else 19.dp))
        }
    }
}
