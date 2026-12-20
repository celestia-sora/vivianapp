package com.celestiasora.vivian.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode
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
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    val scrim by animateFloatAsState(if (visible) .48f else 0f, tween(190), label = "historyScrim")
    val close = tr("close")
    val heading = tr("conv.historyTitle")
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = if (maxWidth < 600.dp) (maxWidth * .88f).coerceAtMost(390.dp)
            else (maxWidth * .43f).coerceIn(350.dp, 440.dp)
        if (scrim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrim)))
        if (visible) Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(maxWidth - width)
            .clickable(role = Role.Button, onClick = onDismiss)
            .semantics { contentDescription = close })
        AnimatedVisibility(visible, Modifier.align(Alignment.CenterStart),
            enter = slideInHorizontally(tween(230)) { -it }, exit = slideOutHorizontally(tween(180)) { -it }) {
            val dark = state.themeMode == ThemeMode.DARK ||
                (state.themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
            val surface = if (dark) Color(0xFF19191B) else Color(0xFFFFFAFD)
            val ink = if (dark) Color(0xFFF7EEF3) else Color(0xFF2C2028)
            val muted = if (dark) Color(0xFFC5B7C0) else Color(0xFF6F5363)
            val accent = if (dark) Color(0xFFF5C4DC) else Color(0xFF9B3260)
            val selected = if (dark) Color(0xFF493A44) else Color(0xFFF8D9E9)
            val selectedChat = if (dark) Color(0xFF312E34) else Color(0xFFFBEAF4)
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
                Triple(Screen.CHAT, drawerText("Chat", "แชต", "チャット", "채팅", "聊天"), Icons.AutoMirrored.Rounded.Chat),
                Triple(Screen.COMPANION, "Companion", Icons.Rounded.FavoriteBorder),
                Triple(Screen.MENU, drawerText("More", "เพิ่มเติม", "その他", "더 보기", "更多"), Icons.Rounded.GridView),
            )
            Surface(Modifier.width(width).fillMaxHeight().semantics { paneTitle = heading },
                shape = RoundedCornerShape(topEnd = 27.dp, bottomEnd = 27.dp),
                color = surface, contentColor = ink, shadowElevation = 10.dp) {
                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(14.dp)) {
                        if (searching) {
                            VivianSafeInput(value = query, onChange = { query = it.take(120) }, label = tr("conv.searchPh"),
                                ink = ink, muted = muted, line = muted.copy(alpha = .34f), accent = accent, surface = surface,
                                modifier = Modifier.fillMaxWidth(), fieldModifier = Modifier.focusRequester(searchFocus), enabled = visible,
                                trailing = {
                                    IconButton(onClick = { query = ""; searching = false }) { Icon(Icons.Rounded.Close, close) }
                                })
                        }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        nav.forEach { (screen, label, icon) -> item(key = "nav-$screen") {
                            val active = state.screen == screen || (screen == Screen.MENU &&
                                state.screen != Screen.CHAT && state.screen != Screen.COMPANION)
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
                                .background(if (active) selected else Color.Transparent)
                                .selectable(active, enabled = visible, role = Role.Tab) {
                                    onDismiss(); onNavigate(screen)
                                }.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(icon, null, tint = if (active) accent else ink)
                                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        } }
                        item(key = "heading") {
                            HorizontalDivider(Modifier.padding(vertical = 11.dp, horizontal = 5.dp), color = muted.copy(alpha = .28f))
                            Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(entries.size.toString(), color = muted, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        items(entries, key = { "chat-${it.id}" }) { entry ->
                            val active = entry.id == state.conversationId
                            Column(Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(16.dp))
                                .background(if (active) selectedChat else Color.Transparent)
                                .selectable(active, enabled = visible, role = Role.Button) {
                                    onDismiss(); onOpen(entry.id)
                                }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                Text(entry.title.ifBlank { untitled }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (entry.updatedAt > 0) Text(dateFormat.format(Date(entry.updatedAt)),
                                    color = muted, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (state.loadingConversations || loadingMore) item(key = "loading") {
                            Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(17.dp), color = accent, strokeWidth = 2.dp)
                                Text(tr("conv.loadingList"), color = muted)
                            }
                        } else if (loadError) item(key = "error") {
                            Text(drawerText("Could not load chats.", "โหลดแชตไม่สำเร็จ", "読み込めませんでした", "불러오지 못했어요", "加载失败"),
                                modifier = Modifier.padding(10.dp), color = muted)
                            TextButton(onClick = onRefresh, enabled = visible) { Text(tr("update.retryBtn"), color = accent) }
                        } else if (entries.isEmpty()) item(key = "empty") {
                            Text(tr(if (query.isBlank()) "conv.noConvs" else "conv.noMatch"),
                                modifier = Modifier.padding(10.dp), color = muted)
                        }
                        if (hasMore && !loadingMore && !state.loadingConversations) item(key = "older") {
                            TextButton(onClick = onLoadMore, enabled = visible) {
                                Text(drawerText("Load older chats", "โหลดแชตเก่า", "以前のチャットを表示", "이전 채팅 불러오기", "加载更早的聊天"), color = accent)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { onDismiss(); onNew() }, enabled = visible,
                            colors = ButtonDefaults.buttonColors(containerColor = selected, contentColor = accent)) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(drawerText("New", "แชตใหม่", "新規", "새 채팅", "新聊天"))
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { searching = !searching; if (!searching) query = "" }, enabled = visible) {
                            Icon(Icons.Rounded.Search, tr("conv.searchPh"), tint = muted)
                        }
                        IconButton(onClick = { onDismiss(); onNavigate(Screen.SETTINGS) }, enabled = visible) {
                            Icon(Icons.Rounded.Settings, tr("title.settings"), tint = muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun drawerText(en: String, th: String, ja: String, ko: String, zh: String): String =
    when (LocalUiLang.current) {
        UiLang.EN -> en
        UiLang.TH -> th
        UiLang.JA -> ja
        UiLang.KO -> ko
        UiLang.ZH -> zh
    }
