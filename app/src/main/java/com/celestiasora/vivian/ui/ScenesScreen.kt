package com.celestiasora.vivian.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.SceneItem

private val sceneTileShape = RoundedCornerShape(22.dp)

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
    val palette = webMobilePalette(state.themeMode)
    var addDialog by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<SceneItem?>(null) }
    val active = state.scenes.find { it.id == state.activeSceneId }

    Column(
        Modifier.fillMaxSize().background(palette.bg).statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.widthIn(max = 800.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SceneIconAction(WebGlyph.Back, tr("back"), palette, onBack)
            Text(
                tr("title.scenes"),
                Modifier.weight(1f).padding(horizontal = 7.dp),
                style = webType(22, palette.fg, FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            SceneIconAction(WebGlyph.Close, tr("close"), palette, onClose)
            SceneIconAction(WebGlyph.Refresh, tr("memory.reload"), palette, onRefresh, state.loadingScenes)
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(144.dp),
            modifier = Modifier.widthIn(max = 800.dp).fillMaxWidth().weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "current") {
                CurrentSceneCard(active, background, palette)
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "label") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("scene.gallery"),
                        Modifier.weight(1f).padding(start = 3.dp, end = 8.dp),
                        style = webType(15, palette.muted, FontWeight.Medium),
                    )
                    VivianGrowthAction(action = { addDialog = true }, modifier = Modifier.width(132.dp).height(48.dp)) {
                        Row(
                            Modifier.fillMaxSize().background(palette.highlight, CircleShape)
                                .border(1.dp, palette.border, CircleShape).padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Text(tr("scene.add"), style = webType(13, palette.accent, FontWeight.SemiBold),
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            item(key = "none") {
                ClearSceneTile(state.activeSceneId == null, palette) { onSelect(null) }
            }
            items(state.scenes, key = { it.id }) { scene ->
                SceneTile(scene, scene.id == state.activeSceneId, palette, loadThumbnail, cachedThumbnail,
                    onClick = { onSelect(scene.id) }, onDelete = { deleteTarget = scene })
            }
        }
    }

    if (addDialog) {
        AddSceneDialog(
            palette = palette,
            onDismiss = { addDialog = false },
            onAddUrl = { label, url -> addDialog = false; onAddFromUrl(label, url) },
            onAddUpload = { label, uri -> addDialog = false; onUpload(label, uri) },
        )
    }
    deleteTarget?.let { scene ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            shape = RoundedCornerShape(26.dp),
            containerColor = palette.surface,
            title = { Text(tr("scene.deleteTitle"), style = webType(20, palette.fg, FontWeight.SemiBold)) },
            text = { Text(trFormat("scene.deleteBody", scene.label), style = webType(14, palette.muted)) },
            confirmButton = {
                SceneDialogAction(tr("delete"), if (palette.dark) Color(0xFFFFB3C0) else Color(0xFF9C284D)) {
                    deleteTarget = null
                    onDelete(scene.id)
                }
            },
            dismissButton = { SceneDialogAction(tr("cancel"), palette.muted) { deleteTarget = null } },
        )
    }
}

@Composable
private fun SceneIconAction(
    glyph: WebGlyph,
    label: String,
    palette: WebMobilePalette,
    action: () -> Unit,
    loading: Boolean = false,
) {
    VivianGrowthButton(action, Modifier.semantics { contentDescription = label }, enabled = !loading) {
        Box(
            Modifier.fillMaxSize().border(1.dp, palette.border, CircleShape).background(palette.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = palette.accent, strokeWidth = 2.dp)
            else WebIcon(glyph, palette.fg)
        }
    }
}

@Composable
private fun CurrentSceneCard(active: SceneItem?, background: ImageBitmap?, palette: WebMobilePalette) {
    Box(
        Modifier.fillMaxWidth().height(176.dp).clip(sceneTileShape).background(palette.surface)
            .border(1.dp, palette.border, sceneTileShape),
    ) {
        val title = active?.label ?: tr("scene.stageDefault")
        val subtitle = tr(if (active == null) "scene.noneSelected" else "scene.current")
        if (background != null) {
            Image(background, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9191418))),
            ))
            Column(Modifier.align(Alignment.BottomStart).padding(15.dp)) {
                Text(title, style = webType(17, Color.White, FontWeight.SemiBold), maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = webType(13, Color(0xFFF3EBEF)))
            }
        } else {
            Column(
                Modifier.align(Alignment.Center).padding(start = 15.dp, end = 15.dp, top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(44.dp).background(palette.highlight, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center) {
                    WebIcon(WebGlyph.Image, palette.accent)
                }
                Text(title, style = webType(16, palette.fg, FontWeight.SemiBold), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Text(subtitle, style = webType(13, palette.muted), textAlign = TextAlign.Center)
            }
        }
        Text(
            tr(if (active == null) "scene.auto" else "scene.manual"),
            Modifier.align(Alignment.TopEnd).padding(10.dp)
                .background(palette.surface, CircleShape).border(1.dp, palette.border, CircleShape)
                .padding(horizontal = 11.dp, vertical = 4.dp),
            style = webType(12, palette.accent, FontWeight.Medium),
        )
    }
}

@Composable
private fun ClearSceneTile(active: Boolean, palette: WebMobilePalette, onClick: () -> Unit) {
    VivianGrowthAction(
        onClick, Modifier.fillMaxWidth().height(145.dp).semantics { selected = active },
    ) {
        Column(
            Modifier.fillMaxSize().background(if (active) palette.highlight else palette.surface, sceneTileShape)
                .border(1.dp, if (active) palette.accent else palette.border, sceneTileShape).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            WebIcon(if (active) WebGlyph.Check else WebGlyph.Image, palette.accent)
            Text(tr("scene.closeTile"), style = webType(14, palette.fg, FontWeight.SemiBold),
                textAlign = TextAlign.Center)
            Text(tr("scene.useDefault"), style = webType(12, palette.muted), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SceneTile(
    scene: SceneItem,
    active: Boolean,
    palette: WebMobilePalette,
    loadThumbnail: suspend (String) -> ImageBitmap?,
    cachedThumbnail: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    var bitmap by remember(scene.thumbnailUrl) { mutableStateOf(cachedThumbnail(scene.thumbnailUrl)) }
    LaunchedEffect(scene.thumbnailUrl) { if (bitmap == null) bitmap = loadThumbnail(scene.thumbnailUrl) }
    // Separate targets: pressing Delete does not trigger or animate scene selection.
    Box(Modifier.fillMaxWidth().height(145.dp)) {
        VivianGrowthAction(onClick, Modifier.fillMaxSize().semantics { selected = active }) {
            Column(
                Modifier.fillMaxSize().clip(sceneTileShape).background(palette.surface)
                    .border(1.dp, if (active) palette.accent else palette.border, sceneTileShape),
            ) {
                Box(Modifier.fillMaxWidth().weight(1f).background(palette.subtle),
                    contentAlignment = Alignment.Center) {
                    val preview = bitmap
                    if (preview != null) Image(preview, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else WebIcon(WebGlyph.Image, palette.accent.copy(alpha = .75f))
                    if (active) {
                        Box(Modifier.align(Alignment.TopStart).padding(9.dp).size(28.dp)
                            .background(palette.highlight, CircleShape), contentAlignment = Alignment.Center) {
                            WebIcon(WebGlyph.Check, palette.accent, Modifier.size(16.dp))
                        }
                    }
                }
                Text(scene.label, Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    style = webType(14, palette.fg, FontWeight.Medium),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val deleteLabel = tr("scene.deleteTile")
        VivianGrowthButton(onDelete,
            Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 3.dp)
                .semantics { contentDescription = deleteLabel }) {
            Box(
                Modifier.size(34.dp).background(palette.surface, CircleShape).border(1.dp, palette.border, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(17.dp), tint = palette.fg)
            }
        }
    }
}

@Composable
private fun AddSceneDialog(
    palette: WebMobilePalette,
    onDismiss: () -> Unit,
    onAddUrl: (String, String) -> Unit,
    onAddUpload: (String, Uri) -> Unit,
) {
    var label by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var uri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked != null) uri = picked
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = palette.surface,
        title = { Text(tr("scene.addTitle"), style = webType(20, palette.fg, FontWeight.SemiBold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SceneFormChoice(tr("scene.tabUpload"), Icons.Rounded.Upload, mode == 0, palette,
                        Modifier.weight(1f)) { mode = 0 }
                    SceneFormChoice(tr("scene.tabLink"), Icons.Rounded.Link, mode == 1, palette,
                        Modifier.weight(1f)) { mode = 1 }
                }
                SceneField(label, { if (it.length <= 50) label = it }, tr("scene.namePh"), palette)
                if (mode == 0) {
                    SceneFormChoice(tr(if (uri == null) "scene.pickImage" else "scene.pickedImage"),
                        Icons.Rounded.Upload, uri != null, palette, Modifier.fillMaxWidth()) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                } else {
                    SceneField(url, { url = it }, "https://", palette, KeyboardType.Uri)
                }
                Text(tr("scene.note"), style = webType(12, palette.muted))
            }
        },
        confirmButton = {
            SceneDialogAction(tr("scene.addConfirm"), palette.accent,
                enabled = label.isNotBlank() && (if (mode == 0) uri != null else url.isNotBlank())) {
                if (mode == 0) uri?.let { onAddUpload(label.trim(), it) }
                else onAddUrl(label.trim(), url.trim())
            }
        },
        dismissButton = { SceneDialogAction(tr("cancel"), palette.muted, action = onDismiss) },
    )
}

@Composable
private fun SceneFormChoice(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    chosen: Boolean,
    palette: WebMobilePalette,
    modifier: Modifier,
    action: () -> Unit,
) {
    VivianGrowthAction(action, modifier.height(48.dp).semantics { selected = chosen }) {
        val shape = RoundedCornerShape(15.dp)
        Row(
            Modifier.fillMaxSize().background(if (chosen) palette.highlight else palette.subtle, shape)
                .border(1.dp, palette.border, shape).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Icon(icon, null, Modifier.size(17.dp), tint = palette.accent)
            Text(label, style = webType(13, palette.fg), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SceneField(value: String, change: (String) -> Unit, hint: String, palette: WebMobilePalette,
                       keyboardType: KeyboardType = KeyboardType.Text) {
    val shape = RoundedCornerShape(15.dp)
    BasicTextField(
        value = value, onValueChange = change, singleLine = true,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
        textStyle = webType(15, palette.fg), cursorBrush = SolidColor(palette.accent),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).background(palette.subtle, shape)
                .border(1.dp, palette.border, shape).padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, style = webType(15, palette.muted), maxLines = 1)
                inner()
            }
        },
    )
}

@Composable
private fun SceneDialogAction(label: String, tint: Color, enabled: Boolean = true, action: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    TextButton(enabled = enabled, onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }) {
        Text(label, style = webType(14, if (enabled) tint else tint.copy(alpha = .45f), FontWeight.SemiBold))
    }
}
