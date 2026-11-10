package com.celestiasora.vivian.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.SceneItem
import com.celestiasora.vivian.ui.theme.Lavender
import com.celestiasora.vivian.ui.theme.Orchid
import com.celestiasora.vivian.ui.theme.Plum

@Composable
fun ScenesScreen(
    state: AppState,
    background: ImageBitmap?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (String?) -> Unit,
    onAddFromUrl: (String, String) -> Unit,
    onUpload: (String, Uri) -> Unit,
    onDelete: (String) -> Unit,
    loadThumbnail: suspend (String) -> ImageBitmap?,
    cachedThumbnail: (String) -> ImageBitmap?,
) {
    var addDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<SceneItem?>(null) }
    val active = state.scenes.find { it.id == state.activeSceneId }

    Box(Modifier.fillMaxSize()) {
        StageBackground(scene = background)
        Column(Modifier.fillMaxSize()) {
            VivianTopBar(
                title = "ฉาก",
                subtitle = "เปลี่ยนบรรยากาศรอบตัว Vivian",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onRefresh, enabled = !state.loadingScenes) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "โหลดใหม่",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(2) }, key = "current") {
                    CurrentSceneCard(active, background)
                }
                item(span = { GridItemSpan(2) }, key = "label") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("คลังฉาก")
                        Spacer(Modifier.weight(1f))
                        if (state.loadingScenes) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                item(key = "none") {
                    ClearSceneTile(active = state.activeSceneId == null) { onSelect(null) }
                }
                items(state.scenes, key = { it.id }) { scene ->
                    SceneTile(
                        scene = scene,
                        active = scene.id == state.activeSceneId,
                        loadThumbnail = loadThumbnail,
                        cachedThumbnail = cachedThumbnail,
                        onClick = { onSelect(scene.id) },
                        onDelete = { deleteTarget = scene },
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { addDialog = true },
            containerColor = Lavender,
            contentColor = Plum,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("เพิ่มฉาก", fontWeight = FontWeight.SemiBold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp),
        )
    }

    if (addDialog) {
        AddSceneDialog(
            onDismiss = { addDialog = false },
            onAddUrl = { label, url ->
                addDialog = false
                onAddFromUrl(label, url)
            },
            onAddUpload = { label, uri ->
                addDialog = false
                onUpload(label, uri)
            },
        )
    }

    deleteTarget?.let { scene ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("ลบฉากนี้?") },
            text = { Text("“${scene.label}” จะถูกลบออกจากคลังฉากของคุณ") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    onDelete(scene.id)
                }) {
                    Text("ลบ", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("ยกเลิก", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun CurrentSceneCard(active: SceneItem?, background: ImageBitmap?) {
    GlassCard(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2A1533), Color(0xFF5D3676), Color(0xFF9A6CB8))
                    )
                )
        ) {
            if (background != null) {
                Image(
                    bitmap = background,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = active?.label ?: "เวทีกลางคืนของ Vivian",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Text(
                    text = if (active == null) "ยังไม่ได้เลือกฉาก" else "ฉากปัจจุบัน",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Tag(if (active == null) "อัตโนมัติ" else "เลือกเอง", Orchid, textColor = Color.White)
            }
        }
    }
}

@Composable
private fun ClearSceneTile(active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (active) Lavender.copy(alpha = 0.16f) else glassFill(0.06f),
        border = BorderStroke(
            1.dp,
            if (active) Lavender.copy(alpha = 0.6f) else glassBorder(),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.05f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "ปิดฉาก",
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "ใช้เวทีเริ่มต้น",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun SceneTile(
    scene: SceneItem,
    active: Boolean,
    loadThumbnail: suspend (String) -> ImageBitmap?,
    cachedThumbnail: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    var bitmap by remember(scene.thumbnailUrl) { mutableStateOf(cachedThumbnail(scene.thumbnailUrl)) }
    LaunchedEffect(scene.thumbnailUrl) {
        if (bitmap == null) bitmap = loadThumbnail(scene.thumbnailUrl)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = glassFill(0.06f),
        border = BorderStroke(
            if (active) 1.5.dp else 1.dp,
            if (active) Lavender.copy(alpha = 0.85f) else glassBorder(),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF3B1B4B), Color(0xFF6E4690)))
                    )
            ) {
                val preview = bitmap
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        contentDescription = scene.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(26.dp),
                    )
                }
                if (active) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Lavender,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "ลบฉาก",
                        modifier = Modifier.size(16.dp),
                        tint = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
            Text(
                text = scene.label,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AddSceneDialog(
    onDismiss: () -> Unit,
    onAddUrl: (String, String) -> Unit,
    onAddUpload: (String, Uri) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var uri by remember { mutableStateOf<Uri?>(null) }
    var mode by remember { mutableStateOf(0) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked != null) uri = picked
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text("เพิ่มฉากใหม่") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagSelectable("อัปโหลดรูป", mode == 0, Icons.Rounded.Upload) { mode = 0 }
                    TagSelectable("ลิงก์รูป", mode == 1, Icons.Rounded.Link) { mode = 1 }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { if (it.length <= 50) label = it },
                    label = { Text("ชื่อฉาก") },
                    placeholder = { Text("เช่น ห้องนอนยามค่ำ") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                if (mode == 0) {
                    Surface(
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = glassFill(0.07f),
                        border = BorderStroke(1.dp, glassBorder()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                text = if (uri == null) "เลือกรูป (ไม่เกิน 8 MB)" else "เลือกรูปแล้ว · แตะเพื่อเปลี่ยน",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("ลิงก์รูปภาพ") },
                        placeholder = { Text("https://…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "รูปจะถูกประมวลผลและเก็บไว้ในคลังฉากของคุณ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (mode == 0) {
                        uri?.let { onAddUpload(label.trim(), it) }
                    } else {
                        onAddUrl(label.trim(), url.trim())
                    }
                },
                enabled = label.isNotBlank() && (if (mode == 0) uri != null else url.isNotBlank()),
            ) {
                Text("เพิ่ม", color = MaterialTheme.colorScheme.primary)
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
private fun TagSelectable(text: String, selected: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Lavender.copy(alpha = 0.9f) else glassFill(0.07f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = if (selected) Plum else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Plum else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
