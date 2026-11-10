package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.MemoryItem
import com.celestiasora.vivian.ui.theme.Blush
import com.celestiasora.vivian.ui.theme.Lavender
import com.celestiasora.vivian.ui.theme.Mint
import com.celestiasora.vivian.ui.theme.Orchid

@Composable
fun MemoryScreen(
    state: AppState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSave: (Int?, String, String, Int) -> Unit,
    onDelete: (Int) -> Unit,
) {
    var editing by remember { mutableStateOf<MemoryItem?>(null) }
    var creating by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        StageBackground(scene = null, showScene = false)
        Column(Modifier.fillMaxSize()) {
            VivianTopBar(
                title = "ความทรงจำ",
                subtitle = "${state.memories.size} เรื่องที่ Vivian จำได้",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onRefresh, enabled = !state.loadingMemories) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "โหลดใหม่",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(onClick = { creating = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "เพิ่มความทรงจำ",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "companion") { CompanionCard(state) }
                item(key = "label") { SectionLabel("สิ่งที่ Vivian จดจำ") }
                if (state.loadingMemories && state.memories.isEmpty()) {
                    item(key = "loading") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (!state.loadingMemories && state.memories.isEmpty()) {
                    item(key = "empty") {
                        EmptyHint("ยังไม่มีความทรงจำ — คุยกับ Vivian แล้วเธอจะจำเอง")
                    }
                }
                items(state.memories, key = { it.id }) { memory ->
                    MemoryCard(
                        memory = memory,
                        onEdit = { editing = memory },
                        onDelete = { onDelete(memory.id) },
                    )
                }
                item(key = "spacer") { Spacer(Modifier.height(16.dp)) }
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
}

@Composable
private fun CompanionCard(state: AppState) {
    val companion = state.companion
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VivianOrb(66.dp, speaking = state.speaking)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Vivian",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag(moodLabel(companion?.mood ?: "calm"), Lavender)
                        Tag("ความใกล้ชิด ${companion?.familiarity ?: 8}%", Orchid)
                    }
                }
            }
            if (companion != null) {
                Spacer(Modifier.height(16.dp))
                Meter("ความผูกพัน", companion.affinity, Lavender)
                Spacer(Modifier.height(10.dp))
                Meter("ความไว้ใจ", companion.trust, Mint)
                Spacer(Modifier.height(10.dp))
                Meter("ความสนิท", companion.familiarity, Blush)
            }
        }
    }
}

@Composable
private fun Meter(label: String, value: Int, color: Color) {
    val ratio = (value.coerceIn(0, 100)) / 100f
    Column {
        Row {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${value.coerceIn(0, 100)}",
                style = MaterialTheme.typography.labelMedium,
                color = readableAccent(color),
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(ratio.coerceAtLeast(0.02f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), color)))
            )
        }
    }
}

@Composable
private fun MemoryCard(memory: MemoryItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 8.dp)) {
            Text(
                text = memory.memory,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tag(memory.category, Orchid)
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(5) { index ->
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index < memory.importance) Lavender else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "แก้ไข",
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "ลบ",
                        modifier = Modifier.size(18.dp),
                        tint = Blush.copy(alpha = 0.85f),
                    )
                }
            }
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
    var importance by remember { mutableStateOf((existing?.importance ?: 3).toFloat()) }
    val categories = listOf("general", "preference", "relationship", "event", "goal")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text(if (existing == null) "เพิ่มความทรงจำ" else "แก้ไขความทรงจำ") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 500) text = it },
                    placeholder = { Text("เช่น ชอบชาเย็นหวานน้อย") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${text.length}/500",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "หมวดหมู่",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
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
                        text = "ความสำคัญ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = importance.toInt().toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = importance,
                    onValueChange = { importance = it },
                    valueRange = 1f..5f,
                    steps = 3,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(existing?.id, text.trim(), category, importance.toInt()) },
                enabled = text.isNotBlank(),
            ) {
                Text("บันทึก", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Lavender.copy(alpha = 0.9f) else glassFill(0.07f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) Color.Transparent else glassBorder(),
        ),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (selected) Color(0xFF241329) else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
