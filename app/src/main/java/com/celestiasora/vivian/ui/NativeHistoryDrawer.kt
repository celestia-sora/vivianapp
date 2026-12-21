package com.celestiasora.vivian.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.Screen
import java.util.Date

internal fun historyTitleMatches(title: String, query: String): Boolean =
    query.trim().split(Regex("\\s+")).all { title.contains(it, ignoreCase = true) }

@Composable
internal fun NativeHistoryDrawer(
    visible: Boolean,
    state: AppState,
    onDismiss: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onNew: () -> Unit,
    onOpen: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    hasMore: Boolean = false,
    loadingMore: Boolean = false,
    loadError: Boolean = false,
    moreSource: MorePanelSource? = null,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    val scrim by animateFloatAsState(if (visible) .48f else 0f, tween(if (visible) 190 else 240), label = "historyScrim")
    val close = tr("close")
    val heading = tr("conv.historyTitle")
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = if (maxWidth < 600.dp) (maxWidth * .88f).coerceAtMost(390.dp)
            else (maxWidth * .43f).coerceIn(350.dp, 440.dp)
        val widthPx = with(LocalDensity.current) { width.toPx() }
        val drag = rememberHistoryDrawerDrag(visible, widthPx)
        val alpha = (scrim * (1f - drag.distancePx / widthPx.coerceAtLeast(1f))).coerceIn(0f, .48f)
        if (visible || scrim > 0f) Box(Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = alpha))
            .pointerInput(Unit) {
                // Absorb taps in uncovered regions until the drawer is gone; its controls are above.
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            })
        if (visible) Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(maxWidth - width)
            .clickable(role = Role.Button, onClick = onDismiss).semantics { contentDescription = close })
        MoreDrawerMotion(visible, moreSource, width, Modifier.align(Alignment.CenterStart)) {
            val palette = webMobilePalette(state.themeMode)
            val context = LocalContext.current
            val dateFormat = remember(context) { DateFormat.getDateFormat(context) }
            val untitled = tr("conv.untitled")
            var searching by remember { mutableStateOf(false) }
            var query by remember { mutableStateOf("") }
            val searchFocus = remember { FocusRequester() }
            LaunchedEffect(visible, searching) {
                if (visible && searching) searchFocus.requestFocus()
            }
            val entries = remember(state.conversations, query, untitled) {
                state.conversations.filter { historyTitleMatches(it.title.ifBlank { untitled }, query) }
            }
            val nav = listOf(
                Triple(Screen.CHAT, webCopy("Chat", "แชต", "チャット", "채팅", "聊天"), Icons.AutoMirrored.Rounded.Chat),
                Triple(Screen.COMPANION, "Companion", Icons.Rounded.FavoriteBorder),
                Triple(Screen.MENU, webCopy("More", "เพิ่มเติม", "その他", "더 보기", "更多"), Icons.Rounded.GridView),
            )
            Surface(
                Modifier.width(width).fillMaxHeight()
                    .historyDrawerCloseSwipe(visible, widthPx, drag, onDismiss)
                    .graphicsLayer { translationX = -drag.distancePx }
                    .semantics { paneTitle = heading }.testTag("vivian-history-drawer"),
                shape = RoundedCornerShape(topEnd = 27.dp, bottomEnd = 27.dp),
                color = palette.bg, contentColor = palette.fg, border = BorderStroke(1.dp, palette.border),
                shadowElevation = 10.dp,
            ) {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 10.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(heading, Modifier.weight(1f).semantics { heading() },
                            style = webType(20, palette.fg, FontWeight.Bold), maxLines = 2)
                        VivianDestinationRound(WebGlyph.Close, close, palette, enabled = visible, onClick = onDismiss)
                    }
                    if (searching) {
                        VivianSafeInput(
                            value = query, onChange = { query = it.take(120) }, label = tr("conv.searchPh"),
                            ink = palette.fg, muted = palette.muted, line = palette.border, accent = palette.accent,
                            surface = palette.surface, style = webType(15, palette.fg),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                            fieldModifier = Modifier.focusRequester(searchFocus).testTag("vivian-history-search"), enabled = visible,
                            trailing = {
                                VivianDestinationRound(WebGlyph.Close, close, palette, enabled = visible) {
                                    query = ""; searching = false
                                }
                            },
                        )
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        nav.forEach { (screen, label, icon) -> item(key = "nav-$screen") {
                            val active = state.screen == screen || screen == Screen.MENU &&
                                state.screen != Screen.CHAT && state.screen != Screen.COMPANION
                            VivianDestinationAction(
                                palette, { onDismiss(); onNavigate(screen) }, Modifier.fillMaxWidth(),
                                enabled = visible, selected = active, role = Role.Tab,
                                background = if (active) palette.highlight else palette.surface,
                            ) {
                                Icon(icon, null, tint = if (active) palette.accent else palette.muted, modifier = Modifier.size(20.dp))
                                Text(label, style = webType(16, palette.fg, FontWeight.SemiBold))
                            }
                        } }
                        item(key = "heading") {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp, horizontal = 5.dp), color = palette.border)
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(tr("title.conversations"), style = webType(14, palette.muted, FontWeight.SemiBold))
                                Text(entries.size.toString(), style = webType(13, palette.muted))
                            }
                        }
                        items(entries, key = { "chat-${it.id}" }) { entry ->
                            val active = entry.id == state.conversationId
                            VivianDestinationAction(
                                palette, { onDismiss(); onOpen(entry.id) }, Modifier.fillMaxWidth(),
                                enabled = visible, selected = active,
                                background = if (active) palette.highlight else palette.surface,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(entry.title.ifBlank { untitled }, style = webType(15, palette.fg, FontWeight.SemiBold),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (entry.updatedAt > 0L) {
                                        Text(dateFormat.format(Date(entry.updatedAt)), style = webType(12, palette.muted))
                                    }
                                }
                            }
                        }
                        if (state.loadingConversations || loadingMore) item(key = "loading") {
                            Row(
                                Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(Modifier.size(17.dp), color = palette.accent, strokeWidth = 2.dp)
                                Text(tr("conv.loadingList"), style = webType(14, palette.muted))
                            }
                        } else if (loadError) item(key = "error") {
                            Text(webCopy("Could not load chats.", "โหลดแชตไม่สำเร็จ", "読み込めませんでした", "불러오지 못했어요", "加载失败"), Modifier.padding(10.dp), style = webType(14, palette.muted))
                            VivianDestinationAction(palette, onRefresh, enabled = visible) {
                                Text(tr("update.retryBtn"), style = webType(14, palette.accent, FontWeight.SemiBold))
                            }
                        } else if (entries.isEmpty()) item(key = "empty") {
                            Text(tr(if (query.isBlank()) "conv.noConvs" else "conv.noMatch"),
                                Modifier.padding(10.dp), style = webType(14, palette.muted))
                        }
                        if (hasMore && !loadingMore && !state.loadingConversations) item(key = "older") {
                            VivianDestinationAction(palette, onLoadMore, enabled = visible) {
                                Text(webCopy("Load older chats", "โหลดแชตเก่า", "以前のチャットを表示", "이전 채팅 불러오기", "加载更早的聊天"), style = webType(14, palette.accent, FontWeight.SemiBold))
                            }
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        VivianDestinationAction(palette, { onDismiss(); onNew() }, enabled = visible, background = palette.highlight) {
                            Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Text(webCopy("New", "แชตใหม่", "新規", "새 채팅", "新聊天"), style = webType(14, palette.accent, FontWeight.SemiBold))
                        }
                        Spacer(Modifier.weight(1f))
                        VivianDestinationRound(WebGlyph.Search, tr("conv.searchPh"), palette, enabled = visible) {
                            searching = !searching
                            if (!searching) query = ""
                        }
                        VivianDestinationRound(WebGlyph.Settings, tr("title.settings"), palette, enabled = visible) {
                            onDismiss(); onNavigate(Screen.SETTINGS)
                        }
                    }
                }
            }
        }
    }
}
