package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.MemoryItem

@Composable
fun MemoryScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onRefresh: () -> Unit,
    onSave: (Int?, String, String, Int) -> Unit,
    onDelete: (Int) -> Unit,
    onGenerateSummary: () -> Unit,
    onSaveSummary: (String) -> Unit,
) {
    val palette = webMobilePalette(state.themeMode)
    var editing by remember { mutableStateOf<MemoryItem?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var editingSummary by rememberSaveable { mutableStateOf(false) }
    VivianSecondaryRoute(tr("title.memories"), palette, onBack, onClose) {
        item(key = "summary") {
            SummaryPanel(state, palette, onGenerateSummary) { editingSummary = true }
        }
        item(key = "label") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("memory.remembered"), Modifier.weight(1f).padding(start = 3.dp),
                    style = webType(15, palette.muted, FontWeight.Medium))
                SecondaryRoundAction(tr("memory.reload"), palette, onRefresh, enabled = !state.loadingMemories) {
                    if (state.loadingMemories) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                    } else WebIcon(WebGlyph.Refresh, palette.fg)
                }
                SecondaryRoundIcon(tr("memory.add"), Icons.Rounded.Add, palette, { creating = true })
            }
        }
        if (!state.loadingMemories && state.memories.isEmpty()) {
            item(key = "empty") {
                Text(tr("memory.empty"), Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    style = webType(14, palette.muted), textAlign = TextAlign.Center)
            }
        }
        items(state.memories, key = { it.id }) { memory ->
            MemoryRow(memory, palette, onEdit = { editing = memory }, onDelete = { onDelete(memory.id) })
        }
    }
    if (creating || editing != null) {
        MemoryDialog(editing, palette,
            onDismiss = { creating = false; editing = null },
            onSave = { id, text, category, importance ->
                creating = false
                editing = null
                onSave(id, text, category, importance)
            },
        )
    }
    if (editingSummary) {
        EditSummaryDialog(
            state.memorySummary.orEmpty(), state.savingSummary, palette,
            onDismiss = { editingSummary = false },
            onSave = { editingSummary = false; onSaveSummary(it) },
        )
    }
}

@Composable
private fun SummaryPanel(state: AppState, palette: WebMobilePalette, onGenerate: () -> Unit, onEdit: () -> Unit) {
    val feedback = LocalHapticFeedback.current
    SecondaryCard(palette) {
        val current = state.memorySummary
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(webCopy("Memory summary", "สรุปความทรงจำ", "記憶の要約", "기억 요약", "记忆摘要"),
                    style = webType(16, palette.fg, FontWeight.SemiBold))
                Text("GPT-OSS-20B",
                    Modifier.background(palette.highlight, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp),
                    style = webType(11, palette.accent, FontWeight.Medium))
            }
            if (!current.isNullOrBlank()) {
                SecondaryRoundIcon(tr("memory.editSummary"), Icons.Rounded.Edit, palette, onEdit)
            }
            SecondaryRoundAction(tr(if (current.isNullOrBlank()) "memory.makeSummary" else "memory.remakeSummary"),
                palette, onGenerate, enabled = !state.generatingSummary) {
                if (state.generatingSummary) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                } else WebIcon(WebGlyph.Refresh, palette.fg)
            }
        }
        when {
            state.generatingSummary -> Text(tr("memory.generating"), style = webType(14, palette.muted))
            current.isNullOrBlank() -> Text(tr("memory.noSummary"), style = webType(14, palette.muted))
            else -> {
                val shape = RoundedCornerShape(15.dp)
                Text(current, Modifier.fillMaxWidth().clip(shape).background(palette.subtle)
                    .clickable(role = Role.Button) {
                        feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEdit()
                    }.padding(12.dp), style = webType(14, palette.fg))
            }
        }
    }
}

@Composable
private fun MemoryRow(memory: MemoryItem, palette: WebMobilePalette, onEdit: () -> Unit, onDelete: () -> Unit) {
    SecondaryCard(palette) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(memory.category, style = webType(13, palette.accent, FontWeight.SemiBold))
                Row(Modifier.semantics {
                    contentDescription = "${memory.importance.coerceIn(0, 5)}/5"
                }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(5) { index ->
                        Box(Modifier.size(6.dp).background(
                            if (index < memory.importance) palette.accent else palette.track, CircleShape))
                    }
                }
            }
            SecondaryRoundIcon(tr("edit"), Icons.Rounded.Edit, palette, onEdit)
            SecondaryRoundIcon(tr("delete"), Icons.Rounded.DeleteOutline, palette, onDelete,
                tint = if (palette.dark) Color(0xFFFFADB8) else Color(0xFF9C294C))
        }
        Text(memory.memory, style = webType(14, palette.fg))
    }
}

@Composable
private fun EditSummaryDialog(
    initialText: String, saving: Boolean, palette: WebMobilePalette, onDismiss: () -> Unit, onSave: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = palette.surface,
        title = { Text(tr("memory.editSummaryTitle"), style = webType(20, palette.fg, FontWeight.SemiBold)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MemoryField(text, { if (it.length <= 2000) text = it }, tr("memory.summaryPh"), palette, 140.dp)
                Text("${text.length}/2000", Modifier.fillMaxWidth(),
                    style = webType(12, palette.muted), textAlign = TextAlign.End)
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), color = palette.accent, strokeWidth = 2.dp)
            }
        },
        confirmButton = { SecondaryDialogAction(tr("save"), palette.accent, !saving && text.isNotBlank()) { onSave(text.trim()) } },
        dismissButton = { SecondaryDialogAction(tr("cancel"), palette.muted, !saving, onDismiss) },
    )
}

@Composable
private fun MemoryDialog(
    existing: MemoryItem?, palette: WebMobilePalette, onDismiss: () -> Unit,
    onSave: (Int?, String, String, Int) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(existing?.memory ?: "") }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: "general") }
    var importance by rememberSaveable { mutableIntStateOf(existing?.importance ?: 3) }
    val categories = listOf("general", "preference", "relationship", "event", "goal")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = palette.surface,
        title = { Text(tr(if (existing == null) "memory.add" else "memory.editTitle"),
            style = webType(20, palette.fg, FontWeight.SemiBold)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                MemoryField(text, { if (it.length <= 500) text = it }, tr("memory.placeholder"), palette, 96.dp)
                Text("${text.length}/500", Modifier.fillMaxWidth(), style = webType(12, palette.muted), textAlign = TextAlign.End)
                Text(tr("memory.category"), style = webType(13, palette.muted))
                categories.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { option ->
                            MemoryChoice(option, category == option, palette, Modifier.weight(1f)) { category = option }
                        }
                        if (row.size < 3) Spacer(Modifier.weight((3 - row.size).toFloat()))
                    }
                }
                Text(tr("memory.importance"), style = webType(13, palette.muted))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(5) { index ->
                        MemoryChoice((index + 1).toString(), index < importance, palette, Modifier.weight(1f),
                            announcedSelected = index + 1 == importance) { importance = index + 1 }
                    }
                }
            }
        },
        confirmButton = {
            SecondaryDialogAction(tr("save"), palette.accent, text.isNotBlank()) {
                onSave(existing?.id, text.trim(), category, importance)
            }
        },
        dismissButton = { SecondaryDialogAction(tr("cancel"), palette.muted, action = onDismiss) },
    )
}

@Composable
private fun MemoryChoice(
    label: String, chosen: Boolean, palette: WebMobilePalette, modifier: Modifier,
    announcedSelected: Boolean = chosen, action: () -> Unit,
) {
    val shape = RoundedCornerShape(13.dp)
    VivianGrowthAction(action, modifier.height(48.dp).semantics { selected = announcedSelected }) {
        Box(Modifier.fillMaxSize().background(if (chosen) palette.highlight else palette.subtle, shape)
            .border(1.dp, if (chosen) palette.accent else palette.border, shape)
            .padding(4.dp), contentAlignment = Alignment.Center) {
            Text(label, style = webType(12, if (chosen) palette.accent else palette.fg),
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MemoryField(value: String, change: (String) -> Unit, label: String, palette: WebMobilePalette, height: Dp) {
    val shape = RoundedCornerShape(15.dp)
    BasicTextField(
        value = value, onValueChange = change,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        textStyle = webType(15, palette.fg), cursorBrush = SolidColor(palette.accent),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().heightIn(min = height, max = height + 40.dp).background(palette.subtle, shape)
                .border(1.dp, palette.border, shape).padding(12.dp)) {
                if (value.isEmpty()) Text(label, style = webType(15, palette.muted))
                inner()
            }
        },
    )
}
