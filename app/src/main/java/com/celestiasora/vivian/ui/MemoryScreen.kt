package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.MemoryItem
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.Blush
import com.celestiasora.vivian.ui.theme.BorderInkSoft
import com.celestiasora.vivian.ui.theme.DangerInk
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkMuted
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans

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
    var editing by remember { mutableStateOf<MemoryItem?>(null) }
    var creating by remember { mutableStateOf(false) }
    var editingSummary by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        PanelHeader(
            eyebrow = "Vivian / Memories",
            title = "Memories",
            onBack = onBack,
            onClose = onClose,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 15.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "summary") {
                SummaryPanel(
                    state = state,
                    onGenerate = onGenerateSummary,
                    onEdit = { editingSummary = true },
                )
            }

            item(key = "label") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(tr("memory.remembered"))
                    Spacer(Modifier.weight(1f))
                    PanelRoundButton(Icons.Rounded.Refresh, tr("memory.reload"), onRefresh)
                    Spacer(Modifier.width(6.dp))
                    PanelRoundButton(Icons.Rounded.Add, tr("memory.add")) { creating = true }
                }
            }

            if (state.loadingMemories && state.memories.isEmpty()) {
                item(key = "loading") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = Accent,
                        )
                    }
                }
            }

            if (!state.loadingMemories && state.memories.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = tr("memory.empty"),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 15.dp),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            color = InkSoft,
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            items(state.memories, key = { it.id }) { memory ->
                MemoryRow(
                    memory = memory,
                    onEdit = { editing = memory },
                    onDelete = { onDelete(memory.id) },
                )
            }
        }
    }

    if (creating || editing != null) {
        MemoryDialog(
            existing = editing,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { id, text, category, importance ->
                creating = false
                editing = null
                onSave(id, text, category, importance)
            },
        )
    }

    if (editingSummary) {
        EditSummaryDialog(
            initialText = state.memorySummary.orEmpty(),
            saving = state.savingSummary,
            onDismiss = { editingSummary = false },
            onSave = {
                editingSummary = false
                onSaveSummary(it)
            },
        )
    }
}

@Composable
private fun SummaryPanel(
    state: AppState,
    onGenerate: () -> Unit,
    onEdit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x80FFFFFF))
            .border(1.dp, BorderInkSoft, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Memory Summary",
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = InkMuted,
                ),
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x1F7C6AA8))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "GPT-OSS-20B",
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 9.sp,
                        color = Color(0xFF7C6AA8),
                    ),
                )
            }
            Spacer(Modifier.weight(1f))
            if (!state.memorySummary.isNullOrBlank()) {
                PanelRoundButton(Icons.Rounded.Edit, tr("memory.editSummary"), onEdit)
                Spacer(Modifier.width(6.dp))
            }
            if (state.generatingSummary) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Accent,
                )
            } else {
                PanelRoundButton(
                    icon = Icons.Rounded.Refresh,
                    description = if (state.memorySummary.isNullOrBlank()) tr("memory.makeSummary") else tr("memory.remakeSummary"),
                    onClick = onGenerate,
                )
            }
        }

        if (state.generatingSummary) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("memory.generating"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
                )
            }
        } else if (!state.memorySummary.isNullOrBlank()) {
            Text(
                text = state.memorySummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x33F4EFF8))
                    .clickable(onClick = onEdit)
                    .padding(10.dp),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = Ink,
                ),
            )
        } else {
            Text(
                text = tr("memory.noSummary"),
                modifier = Modifier.padding(vertical = 4.dp),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = InkSoft,
                ),
            )
        }
    }
}

@Composable
private fun EditSummaryDialog(
    initialText: String,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFFF9F7FA),
        title = {
            Text(
                text = tr("memory.editSummaryTitle"),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Ink,
                ),
            )
        },
        text = {
            Column {
                WebTextField(
                    value = text,
                    onValueChange = { if (it.length <= 2000) text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = tr("memory.summaryPh"),
                    singleLine = false,
                    minHeight = 140.dp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${text.length}/2000",
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
                    textAlign = TextAlign.End,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text.trim()) },
                enabled = !saving && text.isNotBlank(),
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Accent)
                } else {
                    Text(tr("save"), color = InkMuted)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(tr("cancel"), color = InkSoft)
            }
        },
    )
}

@Composable
private fun PanelRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color(0x14241329))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = Ink, modifier = Modifier.size(15.dp))
    }
}

/** `.memory-list article`: icon, bold category, body, edit button. */
@Composable
private fun MemoryRow(memory: MemoryItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x80FFFFFF))
            .border(1.dp, BorderInkSoft, RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            tint = InkMuted,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = memory.category,
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = InkMuted,
                    ),
                )
                Spacer(Modifier.width(6.dp))
                repeat(5) { index ->
                    Box(
                        Modifier
                            .padding(end = 2.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (index < memory.importance) Accent else Color(0x26241329))
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = memory.memory,
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Ink,
                ),
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x14241329))
                .clickable(onClick = onEdit)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tr("edit"),
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Ink),
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = tr("delete"),
                tint = Color(0xFFA394B3),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun MemoryDialog(
    existing: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (Int?, String, String, Int) -> Unit,
) {
    var text by remember { mutableStateOf(existing?.memory ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "general") }
    var importance by remember { mutableStateOf(existing?.importance ?: 3) }
    val categories = listOf("general", "preference", "relationship", "event", "goal")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFFF9F7FA),
        title = {
            Text(
                text = if (existing == null) tr("memory.add") else tr("memory.editTitle"),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Ink,
                ),
            )
        },
        text = {
            Column {
                WebTextField(
                    value = text,
                    onValueChange = { if (it.length <= 500) text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = tr("memory.placeholder"),
                    singleLine = false,
                    minHeight = 96.dp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${text.length}/500",
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
                    textAlign = TextAlign.End,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = tr("memory.category"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                )
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.take(3).forEach { option ->
                        CategoryChip(option, category == option) { category = option }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.drop(3).forEach { option ->
                        CategoryChip(option, category == option) { category = option }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tr("memory.importance"),
                        modifier = Modifier.weight(1f),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                    )
                    repeat(5) { index ->
                        Box(
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index < importance) Accent else Color(0x24241329)
                                )
                                .clickable { importance = index + 1 },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (index + 1).toString(),
                                style = TextStyle(
                                    fontFamily = SystemSans,
                                    fontSize = 9.sp,
                                    color = if (index < importance) Color.White else InkSoft,
                                ),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(existing?.id, text.trim(), category, importance) },
                enabled = text.isNotBlank(),
            ) {
                Text(tr("save"), color = InkMuted)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("cancel"), color = InkSoft)
            }
        },
    )
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 30.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFFE0D6FF) else Color(0x8CFFFFFF))
            .border(
                1.dp,
                if (selected) Color(0x80B98AD6) else Color(0x26241329),
                CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
