package com.celestiasora.vivian.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.SceneItem
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.BorderInkSoft
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkMuted
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans

@Composable
fun ScenesScreen(
    state: AppState,
    background: ImageBitmap?,
    onBack: () -> Unit,
    onClose: () -> Unit,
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

    Column(Modifier.fillMaxSize()) {
        PanelHeader(
            eyebrow = "Vivian / Scenes",
            title = "Scenes",
            onBack = onBack,
            onClose = onClose,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x14241329))
                        .clickable(enabled = !state.loadingScenes, onClick = onRefresh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.loadingScenes) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Accent,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = tr("memory.reload"),
                            tint = Ink,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            },
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 15.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(2) }, key = "current") {
                CurrentSceneCard(active, background)
            }

            item(span = { GridItemSpan(2) }, key = "label") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(tr("scene.gallery"))
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFE0D6FF))
                            .border(1.dp, Color(0x80B98AD6), RoundedCornerShape(999.dp))
                            .clickable { addDialog = true }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Ink, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tr("scene.add"),
                            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Ink),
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
            containerColor = Color(0xFFF9F7FA),
            title = {
                Text(
                    tr("scene.deleteTitle"),
                    style = TextStyle(fontFamily = SystemSans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Ink),
                )
            },
            text = {
                Text(
                    trFormat("scene.deleteBody", scene.label),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, lineHeight = 20.sp, color = InkSoft),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    onDelete(scene.id)
                }) {
                    Text(tr("delete"), color = Color(0xFFB23A5B))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(tr("cancel"), color = InkSoft)
                }
            },
        )
    }
}

/** `.character-preview`: the live backdrop as a soft lavender card. */
@Composable
private fun CurrentSceneCard(active: SceneItem?, background: ImageBitmap?) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFE0D6FF), Color(0xFFD2C6FA)),
                )
            )
            .border(1.dp, Color(0x26241329), RoundedCornerShape(17.dp))
    ) {
        if (background != null) {
            Image(
                bitmap = background,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC241329))
                        )
                    )
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE0D6FF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "V",
                        style = TextStyle(fontFamily = FontFamily.Serif, fontSize = 38.sp, color = Ink),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr("scene.stageDefault"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = Ink),
                )
                Text(
                    text = tr("scene.noneSelected"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                )
            }
        }

        if (background != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = active?.label ?: tr("scene.stageDefault"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color.White,
                    ),
                )
                Text(
                    text = if (active == null) tr("scene.noneSelected") else tr("scene.current"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Color(0xCCFFFFFF)),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(CircleShape)
                .background(Color(0xB3FFFFFF))
                .border(1.dp, Color(0x26241329), CircleShape)
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (active == null) tr("scene.auto") else tr("scene.manual"),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = InkMuted,
                ),
            )
        }
    }
}

@Composable
private fun ClearSceneTile(active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.05f)
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0x73FFFFFF))
            .border(
                if (active) 1.5.dp else 1.dp,
                if (active) Accent else Color(0x26241329),
                RoundedCornerShape(13.dp),
            )
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Image,
            contentDescription = null,
            tint = if (active) Accent else InkSoft,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = tr("scene.closeTile"),
            style = TextStyle(
                fontFamily = SystemSans,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = Ink,
            ),
        )
        Text(
            text = tr("scene.useDefault"),
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
        )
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0x73FFFFFF))
            .border(
                if (active) 1.5.dp else 1.dp,
                if (active) Accent else Color(0x26241329),
                RoundedCornerShape(13.dp),
            )
            .clickable(onClick = onClick)
            .padding(bottom = 9.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(Brush.linearGradient(listOf(Color(0xFFE9E1FB), Color(0xFFD6C9F2))))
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
                    tint = Color(0x8C8A6FB5),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(22.dp),
                )
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .size(19.dp)
                        .clip(CircleShape)
                        .background(Accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(25.dp)
                    .clip(CircleShape)
                    .background(Color(0xD9FFFFFF))
                    .border(1.dp, Color(0x30241329), CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = tr("scene.deleteTile"),
                    tint = Ink,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Text(
            text = scene.label,
            modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 8.dp),
            style = TextStyle(
                fontFamily = SystemSans,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = Ink,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFFF9F7FA),
        title = {
            Text(
                tr("scene.addTitle"),
                style = TextStyle(fontFamily = SystemSans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Ink),
            )
        },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    TagSelectable(tr("scene.tabUpload"), mode == 0, Icons.Rounded.Upload) { mode = 0 }
                    TagSelectable(tr("scene.tabLink"), mode == 1, Icons.Rounded.Link) { mode = 1 }
                }
                Spacer(Modifier.height(13.dp))
                WebTextField(
                    value = label,
                    onValueChange = { if (it.length <= 50) label = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = tr("scene.namePh"),
                )
                Spacer(Modifier.height(9.dp))
                if (mode == 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x8CFFFFFF))
                            .border(1.dp, Color(0x26241329), RoundedCornerShape(12.dp))
                            .clickable {
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 13.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Upload, null, tint = InkMuted, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = if (uri == null) tr("scene.pickImage") else tr("scene.pickedImage"),
                            style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = Ink),
                        )
                    }
                } else {
                    WebTextField(
                        value = url,
                        onValueChange = { url = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "https://…",
                    )
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = tr("scene.note"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 17.sp, color = InkSoft),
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
                Text(tr("scene.addConfirm"), color = InkMuted)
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
private fun TagSelectable(
    text: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color(0xFFE0D6FF) else Color(0x73FFFFFF))
            .border(
                1.dp,
                if (selected) Color(0x80B98AD6) else Color(0x26241329),
                CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = Ink,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = Ink),
        )
    }
}
