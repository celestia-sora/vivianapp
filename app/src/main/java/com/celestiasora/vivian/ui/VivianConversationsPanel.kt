package com.celestiasora.vivian.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.ChatMessage
import java.util.Date

@Composable
internal fun VivianConversationsPanel(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onNew: () -> Unit,
    onPreview: (String) -> Unit,
    onContinue: () -> Unit,
    onDeletePreview: () -> Unit,
    onDismissPreview: () -> Unit,
) {
    val palette = webMobilePalette(state.themeMode)
    val danger = if (palette.dark) Color(0xFFFFA6BB) else Color(0xFF922947)
    val context = LocalContext.current
    val dateFormat = remember(context) { DateFormat.getDateFormat(context) }
    val untitled = tr("conv.untitled")
    val preview = state.previewConversationId
    var confirmDelete by remember(preview) { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val filtered = remember(state.conversations, query, untitled) {
        state.conversations.filter { historyTitleMatches(it.title.ifBlank { untitled }, query) }
    }
    BackHandler(enabled = preview != null) { onDismissPreview() }

    Box(
        Modifier.fillMaxSize().background(palette.bg).statusBarsPadding().navigationBarsPadding().imePadding()
            .testTag("vivian-conversations"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 680.dp).fillMaxWidth().fillMaxHeight()) {
            WebMobileHeader(
                if (preview == null) tr("title.conversations") else state.previewConversationTitle.ifBlank { tr("conv.historyTitle") },
                palette,
                leading = {
                    VivianDestinationRound(WebGlyph.Back, tr("back"), palette) {
                        if (preview == null) onBack() else onDismissPreview()
                    }
                },
                trailing = { VivianDestinationRound(WebGlyph.Close, tr("close"), palette, onClick = onClose) },
            )
            if (preview != null) {
                if (state.loadingPreview || state.previewMessages.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        HistoryStatus(
                            if (state.loadingPreview) tr("conv.loadingMsgs") else tr("conv.emptyMsgs"),
                            state.loadingPreview, palette,
                        )
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.previewMessages, key = { it.id }) { message -> HistoryBubble(message, palette) }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VivianDestinationAction(palette, { confirmDelete = true }, Modifier.weight(.4f)) {
                        Text(tr("delete"), Modifier.weight(1f), style = webType(15, danger), textAlign = TextAlign.Center)
                    }
                    VivianDestinationAction(palette, onContinue, Modifier.weight(.6f), background = palette.highlight) {
                        Text(tr("conv.continue"), Modifier.weight(1f), style = webType(15, palette.accent, FontWeight.SemiBold),
                            textAlign = TextAlign.Center)
                    }
                }
            } else {
                VivianSafeInput(
                    query, { query = it.take(120) }, tr("conv.searchPh"), palette.fg, palette.muted, palette.border,
                    palette.accent, palette.surface, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp),
                    fieldModifier = Modifier.testTag("vivian-conversations-search"), style = webType(16, palette.fg),
                    trailing = if (query.isBlank()) null else ({
                        VivianDestinationRound(WebGlyph.Close, tr("close"), palette) { query = "" }
                    }),
                )
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        HistoryStatus(
                            tr(when {
                                state.loadingConversations -> "conv.loadingList"
                                state.conversations.isEmpty() -> "conv.noConvs"
                                else -> "conv.noMatch"
                            }),
                            state.loadingConversations, palette,
                        )
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f), state = listState,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filtered, key = { it.id }) { conversation ->
                            val active = conversation.id == state.conversationId
                            VivianDestinationAction(
                                palette, { onPreview(conversation.id) }, Modifier.fillMaxWidth(),
                                selected = active, background = if (active) palette.highlight else palette.surface,
                            ) {
                                WebIcon(WebGlyph.History, if (active) palette.accent else palette.muted, Modifier.size(19.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(conversation.title.ifBlank { untitled }, style = webType(16, palette.fg, FontWeight.SemiBold),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (conversation.updatedAt > 0L) {
                                        Text(dateFormat.format(Date(conversation.updatedAt)), style = webType(13, palette.muted))
                                    }
                                }
                                WebIcon(WebGlyph.Chevron, palette.muted, Modifier.size(16.dp))
                            }
                        }
                        if (state.loadingConversations) item(key = "loading") {
                            HistoryStatus(tr("conv.loadingList"), loading = true, palette)
                        }
                    }
                }
                VivianDestinationAction(
                    palette, onNew, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    background = palette.highlight,
                ) {
                    Text(tr("menu.newChat"), Modifier.weight(1f), style = webType(16, palette.accent, FontWeight.SemiBold),
                        textAlign = TextAlign.Center)
                }
            }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false }, shape = RoundedCornerShape(24.dp), containerColor = palette.surface,
        title = { Text(tr("conv.deleteTitle"), style = webType(21, palette.fg, FontWeight.SemiBold)) },
        text = { Text(tr("conv.deleteBody"), style = webType(15, palette.muted)) },
        confirmButton = {
            VivianDestinationAction(palette, { confirmDelete = false; onDeletePreview() }, border = Color.Transparent) {
                Text(tr("delete"), style = webType(15, danger, FontWeight.SemiBold))
            }
        },
        dismissButton = {
            VivianDestinationAction(palette, { confirmDelete = false }, border = Color.Transparent) {
                Text(tr("cancel"), style = webType(15, palette.muted))
            }
        },
    )
}

@Composable
private fun HistoryStatus(label: String, loading: Boolean, palette: WebMobilePalette) {
    Row(
        Modifier.padding(horizontal = 12.dp, vertical = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
        Text(label, style = webType(14, palette.muted), textAlign = TextAlign.Center)
    }
}

@Composable
private fun HistoryBubble(message: ChatMessage, palette: WebMobilePalette) {
    val user = message.role == "user"
    val shape = RoundedCornerShape(
        topStart = 19.dp, topEnd = 19.dp, bottomStart = if (user) 19.dp else 5.dp, bottomEnd = if (user) 5.dp else 19.dp,
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (user) Alignment.End else Alignment.Start) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth(.88f)
                .background(if (user) palette.highlight else palette.surface, shape).border(1.dp, palette.border, shape)
                .padding(horizontal = 13.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(if (user) tr("chat.bubbleYou") else "Vivian", style = webType(12, palette.accent, FontWeight.SemiBold))
            Text(message.text, style = webType(15, palette.fg))
        }
    }
}
