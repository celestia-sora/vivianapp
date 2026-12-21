package com.celestiasora.vivian.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.CloudModelPack
import com.celestiasora.vivian.data.LocalAvatarPackPrefix
import com.celestiasora.vivian.data.avatarManifest
import java.util.Locale

private val StudioCardShape = RoundedCornerShape(22.dp)
private val StudioRowShape = RoundedCornerShape(16.dp)

private fun studioReadyInk(palette: WebMobilePalette) =
    if (palette.dark) Color(0xFFAAE3C9) else Color(0xFF21674E)
private fun studioReadyFill(palette: WebMobilePalette) =
    if (palette.dark) Color(0xFF2A3F37) else Color(0xFFDDF2E8)
private fun studioDangerInk(palette: WebMobilePalette) =
    if (palette.dark) Color(0xFFFFB8CB) else Color(0xFF91274A)

internal fun formatModelSize(bytes: Long): String = when {
    bytes >= 1L shl 30 -> String.format(Locale.US, "%.1f GB", bytes / 1073741824.0)
    bytes >= 1L shl 20 -> String.format(Locale.US, "%.1f MB", bytes / 1048576.0)
    bytes >= 1L shl 10 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private val textureQualityOptions = listOf(
    "auto" to "Auto · fit this device",
    "1024" to "1024 px",
    "2048" to "2048 px",
    "4096" to "4096 px",
    "original" to "Original · no downscale",
)

private fun loadCurrentPack(
    state: AppState,
    packId: String,
    onSyncModel: (String, String?) -> Unit,
    onSelectModel: (String) -> Unit,
    requestedEntry: String? = null,
) {
    val local = state.syncedModelPacks[packId]
    val entry = requestedEntry ?: local?.manifestPath
    if (local != null && entry != null && (local.manifestPath == entry || entry in local.media)) {
        val modelId = "$packId:$entry"
        if (state.activeModelId != modelId) onSelectModel(modelId)
    } else onSyncModel(packId, requestedEntry)
}

@Composable
fun CharacterScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onRefreshModels: () -> Unit,
    onSyncModel: (String, String?) -> Unit,
    onSelectModel: (String) -> Unit,
    onUnloadModel: () -> Unit,
    onDeleteDeviceModel: (String) -> Unit,
    onDeleteCloudModel: (String) -> Unit,
    onUploadZip: (Uri) -> Unit,
    onImportLocal3D: (Uri) -> Unit,
    onSetTextureQuality: (String) -> Unit,
    onToggleExpression: (String) -> Unit,
    onReloadModel: () -> Unit,
    onResetPosition: () -> Unit,
) {
    val palette = webMobilePalette(state.themeMode)
    var tab by remember { mutableIntStateOf(0) }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onUploadZip)
    }
    val localPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportLocal3D)
    }
    val active3D = state.activeNativeAvatar3D()
    val localAvatars = state.syncedModelPacks.values.filter { it.packId.startsWith(LocalAvatarPackPrefix) }

    Column(
        Modifier.fillMaxSize().background(palette.bg).statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.widthIn(max = 824.dp).fillMaxWidth().padding(start = 17.dp, end = 17.dp, top = 9.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioRoundControl(WebGlyph.Back, tr("back"), palette, onBack)
            Text(tr("title.character"), Modifier.weight(1f).semantics { heading() }, textAlign = TextAlign.Center,
                style = webType(22, palette.fg, FontWeight.SemiBold))
            StudioRoundControl(WebGlyph.Close, tr("close"), palette, onClose)
        }
        LazyColumn(
            modifier = Modifier.widthIn(max = 824.dp).fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 9.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (active3D != null) item(key = "3d-preview") {
                Box(Modifier.fillMaxWidth().height(266.dp).clip(StudioCardShape)
                    .background(palette.subtle).border(1.dp, palette.border, StudioCardShape)) {
                    NativeAvatar3D(active3D, Modifier.fillMaxSize(), state.activeExpressions,
                        state.ttsAmplitude, state.stageResetKey, studio = true)
                }
            }
            item(key = "local-3d") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    StudioFullButton(localCompanion(
                        "Import 3D model (VRM / FBX)", "นำเข้าโมเดล 3D (VRM / FBX)",
                        "3Dモデルを読み込む (VRM / FBX)", "3D 모델 가져오기 (VRM / FBX)", "导入 3D 模型 (VRM / FBX)",
                    ), palette, enabled = !state.uploadingModel && state.syncingModelId == null,
                        onClick = { localPicker.launch(arrayOf("*/*")) },
                        trailing = { StudioUploadIcon(palette, 18) })
                    localAvatars.forEach { item ->
                        val id = "${item.packId}:${item.manifestPath}"
                        StudioFullButton(item.name, palette, enabled = state.activeModelId != id,
                            onClick = { onSelectModel(id) })
                    }
                }
            }
            item(key = "tabs") {
                Row(
                    Modifier.fillMaxWidth().selectableGroup().background(palette.subtle, StudioRowShape)
                        .border(1.dp, palette.border, StudioRowShape).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(tr("char.tabModels"), tr("char.tabExpression"), tr("char.tabPose")).forEachIndexed { index, label ->
                        val active = tab == index
                        StudioControl(
                            palette, Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                            fill = if (active) palette.highlight else Color.Transparent,
                            outline = if (active) palette.accent.copy(alpha = .35f) else Color.Transparent,
                            selection = active, role = Role.Tab,
                            onClick = { tab = index },
                        ) {
                            Text(label, Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
                                style = webType(14, if (active) palette.accent else palette.muted, FontWeight.SemiBold),
                                textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            item(key = "content") {
                when (tab) {
                    0 -> ModelsTab(
                        state = state, palette = palette, onRefreshModels = onRefreshModels,
                        onSyncModel = onSyncModel, onSelectModel = onSelectModel, onUnloadModel = onUnloadModel,
                        onDeleteDeviceModel = onDeleteDeviceModel, onDeleteCloudModel = onDeleteCloudModel,
                        onUploadZip = { zipPicker.launch(arrayOf("*/*")) }, onSetTextureQuality = onSetTextureQuality,
                        onReloadModel = onReloadModel, onResetPosition = onResetPosition,
                    )
                    1 -> ExpressionsTab(state, palette, onToggleExpression)
                    else -> PoseTab(state, palette)
                }
            }
        }
    }
}

@Composable
private fun ModelsTab(
    state: AppState,
    palette: WebMobilePalette,
    onRefreshModels: () -> Unit,
    onSyncModel: (String, String?) -> Unit,
    onSelectModel: (String) -> Unit,
    onUnloadModel: () -> Unit,
    onDeleteDeviceModel: (String) -> Unit,
    onDeleteCloudModel: (String) -> Unit,
    onUploadZip: () -> Unit,
    onSetTextureQuality: (String) -> Unit,
    onReloadModel: () -> Unit,
    onResetPosition: () -> Unit,
) {
    var carouselIndex by remember { mutableIntStateOf(0) }
    var expandedQuality by remember { mutableStateOf(false) }
    var confirmDeleteDevice by remember { mutableStateOf<CloudModelPack?>(null) }
    var confirmDeleteCloud by remember { mutableStateOf<CloudModelPack?>(null) }
    LaunchedEffect(Unit) {
        onRefreshModels()
        StageHost.requestSnapshot()
    }
    LaunchedEffect(state.models.size) {
        if (state.models.isNotEmpty() && carouselIndex >= state.models.size) carouselIndex = 0
    }

    val busy = state.uploadingModel || state.syncingModelId != null
    val pack = if (state.models.isEmpty()) null else state.models.getOrNull(carouselIndex % state.models.size)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (state.loadingModels && state.models.isEmpty()) {
            CircularProgressIndicator(Modifier.padding(5.dp).size(21.dp), strokeWidth = 2.dp, color = palette.accent)
        } else if (pack == null) {
            Text(tr("char.noPacks"), Modifier.fillMaxWidth().background(palette.surface, StudioRowShape).padding(13.dp),
                style = webType(14, palette.muted))
        } else {
            val activeOnDevice = state.activeModelId?.startsWith("${pack.id}:") == true
            val downloading = state.syncingModelId == pack.id
            ModelCard(
                index = carouselIndex, count = state.models.size, pack = pack, palette = palette,
                synced = state.syncedModelPacks.containsKey(pack.id), active = activeOnDevice, busy = busy,
                onCardClick = { loadCurrentPack(state, pack.id, onSyncModel, onSelectModel) },
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                StudioPill(tr("char.prev"), palette, enabled = state.models.size > 1 && !busy) {
                    carouselIndex = (carouselIndex - 1 + state.models.size) % state.models.size
                }
                StudioPill(tr("char.next"), palette, enabled = state.models.size > 1 && !busy) {
                    carouselIndex = (carouselIndex + 1) % state.models.size
                }
            }
            StatusLine(state, pack, palette)
            val availableEntries = pack.manifests.filter { avatarManifest(it.path) }
            if (availableEntries.size > 1) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    availableEntries.forEach { entry ->
                        val format = when {
                            entry.path.endsWith(".vrm", true) -> "VRM"
                            entry.path.endsWith(".fbx", true) -> "FBX"
                            else -> "Live2D"
                        }
                        val selected = state.activeModelId == "${pack.id}:${entry.path}"
                        StudioFullButton("${entry.name} · $format", palette, enabled = !busy && !selected,
                            onClick = { loadCurrentPack(state, pack.id, onSyncModel, onSelectModel, entry.path) },
                            trailing = { if (selected) WebIcon(WebGlyph.Check, palette.accent, Modifier.size(18.dp)) })
                    }
                }
            }
            if (downloading) {
                Text(tr("char.loadingModel") + " ${state.modelSyncProgress}%", style = webType(14, palette.fg, FontWeight.SemiBold))
                StudioProgress(state.modelSyncProgress, palette)
            } else if (!activeOnDevice) {
                StudioFullButton(tr("char.loadModel"), palette, prominent = true,
                    onClick = { loadCurrentPack(state, pack.id, onSyncModel, onSelectModel) })
            } else {
                StudioFullButton(tr("char.loaded"), palette, enabled = false, onClick = {})
                StudioFullButton(tr("char.unloadModel"), palette, enabled = !busy, onClick = onUnloadModel)
            }

            Spacer(Modifier.height(2.dp))
            Text(tr("char.textureQuality"), Modifier.fillMaxWidth().padding(start = 2.dp), style = webType(14, palette.muted))
            Box(Modifier.fillMaxWidth()) {
                StudioFullButton(
                    label = textureQualityOptions.firstOrNull { it.first == state.textureQuality }?.second
                        ?: textureQualityOptions.first().second,
                    palette = palette, onClick = { expandedQuality = true },
                    trailing = { WebIcon(WebGlyph.Select, palette.muted, Modifier.size(17.dp)) },
                )
                DropdownMenu(expanded = expandedQuality, onDismissRequest = { expandedQuality = false },
                    shape = StudioRowShape, containerColor = palette.surface, tonalElevation = 0.dp) {
                    textureQualityOptions.forEach { (value, label) ->
                        val press = rememberVivianControlPress(scaleUp = 1.035f)
                        DropdownMenuItem(
                            modifier = press.visual, interactionSource = press.interactions,
                            text = { Text(label, style = webType(15, palette.fg)) },
                            onClick = { press.activate(); expandedQuality = false; onSetTextureQuality(value) },
                            trailingIcon = if (value == state.textureQuality) {
                                { WebIcon(WebGlyph.Check, palette.accent, Modifier.size(17.dp)) }
                            } else null,
                        )
                    }
                }
            }
            StudioFullButton(tr("char.reloadModel"), palette, onClick = onReloadModel)
            StudioFullButton(tr("char.resetPosition"), palette, onClick = onResetPosition)
            Spacer(Modifier.height(3.dp))
        }

        ImportBox(state.uploadingModel, state.modelUploadProgress,
            !state.uploadingModel && state.syncingModelId == null, palette, onUploadZip)
        Text(tr("char.importDesc"), Modifier.fillMaxWidth().padding(horizontal = 2.dp), style = webType(13, palette.muted))
        state.modelUsage?.let {
            Text(trFormat("char.usage", it), Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                style = webType(13, palette.muted))
        }

        if (pack != null) {
            Spacer(Modifier.height(4.dp))
            val onDevice = state.syncedModelPacks.containsKey(pack.id)
            StudioFullButton(tr("char.deleteDeviceBtn"), palette, enabled = onDevice && !busy, danger = true,
                onClick = { confirmDeleteDevice = pack })
            StudioFullButton(tr("char.deleteCloudBtn"), palette, enabled = !busy, danger = true,
                onClick = { confirmDeleteCloud = pack })
        }
    }

    confirmDeleteDevice?.let { target ->
        StudioDeleteDialog(
            tr("char.deleteDeviceTitle"), trFormat("char.deleteDeviceBody", target.name), palette,
            dismiss = { confirmDeleteDevice = null },
            confirm = { confirmDeleteDevice = null; onDeleteDeviceModel(target.id) },
        )
    }
    confirmDeleteCloud?.let { target ->
        StudioDeleteDialog(
            tr("char.deleteCloudTitle"), trFormat("char.deleteCloudBody", target.name), palette,
            dismiss = { confirmDeleteCloud = null },
            confirm = { confirmDeleteCloud = null; onDeleteCloudModel(target.id) },
        )
    }
}

@Composable
private fun StudioDeleteDialog(
    title: String, description: String, palette: WebMobilePalette, dismiss: () -> Unit, confirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = dismiss,
        shape = StudioCardShape, containerColor = palette.surface, tonalElevation = 0.dp,
        title = { Text(title, style = webType(19, palette.fg, FontWeight.SemiBold)) },
        text = { Text(description, style = webType(15, palette.muted)) },
        confirmButton = { StudioPill(tr("delete"), palette, danger = true, onClick = confirm) },
        dismissButton = { StudioPill(tr("cancel"), palette, onClick = dismiss) },
    )
}

@Composable
private fun ModelCard(
    index: Int,
    count: Int,
    pack: CloudModelPack,
    palette: WebMobilePalette,
    synced: Boolean,
    active: Boolean,
    busy: Boolean,
    onCardClick: () -> Unit,
) {
    val context = LocalContext.current
    val previewVersion by StageHost.previewVersion.collectAsState()
    val previewBitmap = remember(pack.id, previewVersion) {
        val file = StageHost.getPreviewFile(context, pack.id)
        if (file != null && file.exists()) {
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        } else null
    }
    val badge = when {
        active -> tr("char.badgeLoaded")
        synced -> tr("char.badgeOnDevice")
        else -> tr("char.badgeCloud")
    }
    StudioControl(
        palette, Modifier.fillMaxWidth().height(247.dp), enabled = !busy, shape = StudioCardShape,
        fill = palette.subtle, onClick = onCardClick, scaleUp = 1.022f,
    ) {
        Box(Modifier.matchParentSize().clip(StudioCardShape)) {
            if (previewBitmap != null) {
                Image(previewBitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter, modifier = Modifier.matchParentSize())
                // This overlay belongs to user artwork, not app chrome; preserve image contrast in either theme.
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    listOf(Color(0x00000000), Color(0x00000000), Color(0xBF171318), Color(0xEF171318)),
                )))
            }
            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (count > 1) {
                    Text("${index + 1} / $count", Modifier.background(palette.surface, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 5.dp), style = webType(12, palette.muted))
                }
                Spacer(Modifier.weight(1f))
                Text(badge, Modifier.background(if (active) studioReadyFill(palette) else palette.surface, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                    style = webType(12, if (active) studioReadyInk(palette) else palette.fg, FontWeight.SemiBold))
            }

            val overImage = previewBitmap != null
            val shadow = if (overImage) Shadow(color = Color(0xB3000000), blurRadius = 8f) else null
            Column(
                Modifier.align(if (overImage) Alignment.BottomCenter else Alignment.Center)
                    .padding(horizontal = 18.dp, vertical = if (overImage) 14.dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (!overImage) Box(Modifier.size(45.dp).background(palette.highlight, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center) { WebIcon(WebGlyph.Shirt, palette.accent, Modifier.size(22.dp)) }
                Text(pack.name, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    style = webType(19, if (overImage) Color.White else palette.fg, FontWeight.SemiBold).copy(shadow = shadow))
                val modelLocation = if (synced) tr("char.onThisDevice") else tr("char.cloudModel")
                val subtitle = if (pack.byteSize > 0) "$modelLocation · ${formatModelSize(pack.byteSize)}" else modelLocation
                Text(subtitle, textAlign = TextAlign.Center,
                    style = webType(13, if (overImage) Color(0xFFF6EEF3) else palette.muted).copy(shadow = shadow))
            }
        }
    }
}

@Composable
private fun StatusLine(state: AppState, pack: CloudModelPack, palette: WebMobilePalette) {
    val local = state.syncedModelPacks[pack.id]
    val loaded = local != null && state.activeModelId?.startsWith("${pack.id}:") == true
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(7.dp).background(if (loaded) studioReadyInk(palette) else palette.muted, CircleShape))
        Text(when {
            loaded -> trFormat("char.statusLoaded", local.expressions.size, local.motionGroups.size)
            local != null -> tr("char.statusOnDevice")
            else -> tr("char.statusNotDevice")
        }, style = webType(13, palette.muted))
    }
}

@Composable
private fun StudioProgress(progress: Int, palette: WebMobilePalette) {
    LinearProgressIndicator(progress = { (progress / 100f).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(4.dp), color = palette.accent, trackColor = palette.track)
}

@Composable
private fun StudioFullButton(
    label: String,
    palette: WebMobilePalette,
    onClick: () -> Unit,
    enabled: Boolean = true,
    prominent: Boolean = false,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val ink = when {
        !enabled -> palette.muted
        danger -> studioDangerInk(palette)
        prominent -> palette.accent
        else -> palette.fg
    }
    val fill = when {
        !enabled -> palette.subtle
        prominent -> palette.highlight
        else -> palette.surface
    }
    StudioControl(palette, Modifier.fillMaxWidth(), enabled = enabled, fill = fill,
        outline = if (danger && enabled) ink.copy(alpha = .55f) else if (prominent) palette.accent.copy(alpha = .45f) else palette.border,
        onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = webType(15, ink, FontWeight.SemiBold))
            trailing?.invoke()
        }
    }
}

@Composable
private fun StudioPill(
    label: String, palette: WebMobilePalette, enabled: Boolean = true, danger: Boolean = false,
    selection: Boolean? = null, onClick: () -> Unit,
) {
    val ink = when {
        !enabled -> palette.muted
        danger -> studioDangerInk(palette)
        selection == true -> palette.accent
        else -> palette.fg
    }
    StudioControl(palette, enabled = enabled, shape = CircleShape, selection = selection,
        fill = if (selection == true) palette.highlight else if (!enabled) palette.subtle else palette.surface,
        outline = if (selection == true || danger) ink.copy(alpha = .48f) else palette.border, onClick = onClick,
        scaleUp = 1.055f) {
        Text(label, Modifier.padding(horizontal = 13.dp, vertical = 8.dp), textAlign = TextAlign.Center,
            style = webType(14, ink, FontWeight.Medium))
    }
}

@Composable
private fun StudioRoundControl(glyph: WebGlyph, label: String, palette: WebMobilePalette, action: () -> Unit) {
    StudioControl(palette, Modifier.size(48.dp).semantics { contentDescription = label }, shape = CircleShape, onClick = action,
        scaleUp = 1.09f) {
        WebIcon(glyph, palette.fg, Modifier.size(21.dp))
    }
}

/** The hit target and layout stay fixed; only this control's painted surface springs. */
@Composable
private fun StudioControl(
    palette: WebMobilePalette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = StudioRowShape,
    fill: Color = palette.surface,
    outline: Color = palette.border,
    selection: Boolean? = null,
    role: Role = Role.Button,
    onClick: () -> Unit,
    scaleUp: Float = 1.032f,
    content: @Composable BoxScope.() -> Unit,
) {
    val press = rememberVivianControlPress(enabled, scaleUp)
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier.heightIn(min = 48.dp).onFocusChanged { focused = it.isFocused }
            .clickable(press.interactions, indication = null, enabled = enabled, role = role) {
                press.activate()
                onClick()
            }.then(if (selection == null) Modifier else Modifier.semantics { selected = selection }),
        propagateMinConstraints = true, contentAlignment = Alignment.Center,
    ) {
        Box(press.visual.background(fill, shape).border(if (focused) 2.dp else 1.dp,
            if (focused) palette.accent else outline, shape), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
private fun StudioUploadIcon(palette: WebMobilePalette, size: Int) {
    Icon(Icons.Rounded.Upload, contentDescription = null, tint = palette.accent, modifier = Modifier.size(size.dp))
}

@Composable
private fun ImportBox(uploading: Boolean, progress: Int, enabled: Boolean, palette: WebMobilePalette, onUploadZip: () -> Unit) {
    StudioControl(palette, Modifier.fillMaxWidth(), enabled = enabled, shape = StudioCardShape,
        fill = palette.surface, outline = if (uploading) palette.accent else palette.border, onClick = onUploadZip) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (uploading) {
                Text(trFormat("char.uploading", progress), style = webType(15, palette.fg, FontWeight.SemiBold))
                StudioProgress(progress, palette)
                Text(tr("char.uploadNote"), style = webType(13, palette.muted), textAlign = TextAlign.Center)
            } else {
                StudioUploadIcon(palette, 22)
                Text(tr("char.importTitle"), style = webType(15, if (enabled) palette.fg else palette.muted, FontWeight.SemiBold))
                Text(".zip • Max 512.0 MB", style = webType(13, palette.muted))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpressionsTab(state: AppState, palette: WebMobilePalette, onToggleExpression: (String) -> Unit) {
    val local = state.activeModelId?.let { id -> state.syncedModelPacks[id.substringBefore(':')] }
    StudioDetails(palette) {
        if (local == null) {
            Text(tr("char.expressionsEmpty"), style = webType(14, palette.muted))
        } else {
            Text(trFormat("char.expressionsHint", state.activeExpressions.size), style = webType(15, palette.fg))
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                local.expressions.forEach { name ->
                    StudioPill(name, palette, selection = name in state.activeExpressions) { onToggleExpression(name) }
                }
            }
            Text(tr("char.expressionsNote"), style = webType(13, palette.muted))
        }
    }
}

@Composable
private fun PoseTab(state: AppState, palette: WebMobilePalette) {
    val local = state.activeModelId?.let { id -> state.syncedModelPacks[id.substringBefore(':')] }
    StudioDetails(palette) {
        if (local == null) {
            Text(tr("char.expressionsEmpty"), style = webType(14, palette.muted))
        } else {
            Text(trFormat("char.poseCount", local.motionGroups.size), style = webType(15, palette.fg))
            local.motionGroups.forEach { group ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(6.dp).background(palette.accent, CircleShape))
                    Text(group, style = webType(14, palette.fg))
                }
            }
            if (local.motionGroups.isEmpty()) Text(tr("char.poseEmpty"), style = webType(14, palette.muted))
        }
    }
}

@Composable
private fun StudioDetails(palette: WebMobilePalette, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(palette.surface, StudioCardShape)
        .border(1.dp, palette.border, StudioCardShape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}
