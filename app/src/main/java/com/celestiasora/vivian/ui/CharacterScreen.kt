package com.celestiasora.vivian.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.CloudModelPack
import com.celestiasora.vivian.data.LocalAvatarPackPrefix
import com.celestiasora.vivian.data.avatarManifest
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.DangerInk
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans
import java.util.Locale

private val LoadedGreen = Color(0xFF22A06B)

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
    var tab by remember { mutableIntStateOf(0) }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onUploadZip)
    }

    val localPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportLocal3D)
    }
    val active3D = state.activeNativeAvatar3D()
    val localAvatars = state.syncedModelPacks.values.filter { it.packId.startsWith(LocalAvatarPackPrefix) }

    Column(Modifier.fillMaxSize()) {
        PanelHeader(
            eyebrow = "Vivian / Character",
            title = tr("title.character"),
            onBack = onBack,
            onClose = onClose,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 13.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (active3D != null) item(key = "3d-preview") {
                Box(Modifier.fillMaxWidth().height(266.dp).clip(RoundedCornerShape(20.dp))
                    .background(Color(0x33B7A3F0))) {
                    NativeAvatar3D(active3D, Modifier.fillMaxSize(), state.activeExpressions,
                        state.ttsAmplitude, state.stageResetKey, studio = true)
                }
            }
            item(key = "local-3d") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { localPicker.launch(arrayOf("*/*")) },
                        enabled = !state.uploadingModel && state.syncingModelId == null) {
                        Text(localCompanion("Import 3D model (VRM / FBX)", "นำเข้าโมเดล 3D (VRM / FBX)",
                            "3Dモデルを読み込む (VRM / FBX)", "3D 모델 가져오기 (VRM / FBX)", "导入 3D 模型 (VRM / FBX)"))
                    }
                    localAvatars.forEach { item ->
                        val id = "${item.packId}:${item.manifestPath}"
                        TextButton(onClick = { onSelectModel(id) }, enabled = state.activeModelId != id) {
                            Text(item.name)
                        }
                    }
                }
            }
            item(key = "tabs") {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    listOf(
                        tr("char.tabModels"),
                        tr("char.tabExpression"),
                        tr("char.tabPose"),
                    ).forEachIndexed { index, label ->
                        CharacterTab(label = label, selected = tab == index) { tab = index }
                    }
                }
            }

            item(key = "content") {
                when (tab) {
                    0 -> ModelsTab(
                        state = state,
                        onRefreshModels = onRefreshModels,
                        onSyncModel = onSyncModel,
                        onSelectModel = onSelectModel,
                        onUnloadModel = onUnloadModel,
                        onDeleteDeviceModel = onDeleteDeviceModel,
                        onDeleteCloudModel = onDeleteCloudModel,
                        onUploadZip = { zipPicker.launch(arrayOf("*/*")) },
                        onSetTextureQuality = onSetTextureQuality,
                        onReloadModel = onReloadModel,
                        onResetPosition = onResetPosition,
                    )
                    1 -> ExpressionsTab(state = state, onToggleExpression = onToggleExpression)
                    else -> PoseTab(state = state)
                }
            }
        }
    }
}

@Composable
private fun CharacterTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color(0x2EE0D6FF) else Color(0x59FFFFFF))
            .border(
                1.dp,
                if (selected) Color(0x80B98AD6) else Color(0x26241329),
                RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 7.dp),
        style = TextStyle(
            fontFamily = SystemSans,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 12.sp,
            color = Ink,
        ),
    )
}

@Composable
private fun ModelsTab(
    state: AppState,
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
    val pack = if (state.models.isEmpty()) null
    else state.models.getOrNull(carouselIndex % state.models.size)

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (state.loadingModels && state.models.isEmpty()) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Accent,
            )
            Spacer(Modifier.height(18.dp))
        } else if (pack == null) {
            Text(
                text = tr("char.noPacks"),
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
            Spacer(Modifier.height(18.dp))
        } else {
            ModelCard(
                index = carouselIndex,
                count = state.models.size,
                pack = pack,
                synced = state.syncedModelPacks.containsKey(pack.id),
                active = state.activeModelId?.startsWith("${pack.id}:") == true,
                busy = busy,
                onCardClick = {
                    loadCurrentPack(
                        state, pack.id, onSyncModel, onSelectModel,
                    )
                },
            )
            Spacer(Modifier.height(13.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                CarouselPill(tr("char.prev"), enabled = state.models.size > 1 && !busy) {
                    carouselIndex = (carouselIndex - 1 + state.models.size) % state.models.size
                }
                CarouselPill(tr("char.next"), enabled = state.models.size > 1 && !busy) {
                    carouselIndex = (carouselIndex + 1) % state.models.size
                }
            }
            Spacer(Modifier.height(13.dp))
            StatusLine(state, pack)
            val availableEntries = pack.manifests.filter { avatarManifest(it.path) }
            if (availableEntries.size > 1) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    availableEntries.forEach { entry ->
                        val format = when {
                            entry.path.endsWith(".vrm", true) -> "VRM"
                            entry.path.endsWith(".fbx", true) -> "FBX"
                            else -> "Live2D"
                        }
                        val selected = state.activeModelId == "${pack.id}:${entry.path}"
                        TextButton(onClick = { loadCurrentPack(state, pack.id, onSyncModel, onSelectModel, entry.path) },
                            enabled = !busy && !selected) {
                            Text("${entry.name} · $format", maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }


            val activeOnDevice = state.activeModelId?.startsWith("${pack.id}:") == true
            val downloading = state.syncingModelId == pack.id
            if (downloading) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr("char.loadingModel") + " ${state.modelSyncProgress}%",
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = Ink,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { state.modelSyncProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = Accent,
                    trackColor = Color(0x33241329),
                )
            } else if (!activeOnDevice) {
                Spacer(Modifier.height(11.dp))
                FullButton(
                    label = tr("char.loadModel"),
                    onClick = { loadCurrentPack(state, pack.id, onSyncModel, onSelectModel) },
                )
            } else {
                Spacer(Modifier.height(11.dp))
                FullButton(label = tr("char.loaded"), enabled = false, onClick = {})
                Spacer(Modifier.height(9.dp))
                FullButton(
                    label = tr("char.unloadModel"),
                    enabled = !busy,
                    onClick = onUnloadModel,
                )
            }
            Spacer(Modifier.height(15.dp))
        }

        if (pack != null) {
            Text(
                text = tr("char.textureQuality"),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp),
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                FullButton(
                    label = textureQualityOptions
                        .firstOrNull { it.first == state.textureQuality }
                        ?.second ?: "Auto · fit this device",
                    onClick = { expandedQuality = true },
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Ink.copy(alpha = 0.65f),
                            modifier = Modifier
                                .size(15.dp)
                                .rotate(-90f),
                        )
                    },
                )
                DropdownMenu(
                    expanded = expandedQuality,
                    onDismissRequest = { expandedQuality = false },
                ) {
                    textureQualityOptions.forEach { (value, label) ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    style = TextStyle(
                                        fontFamily = SystemSans,
                                        fontSize = 13.sp,
                                        color = Ink,
                                    ),
                                )
                            },
                            onClick = {
                                expandedQuality = false
                                onSetTextureQuality(value)
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            FullButton(tr("char.reloadModel"), onClick = onReloadModel)
            Spacer(Modifier.height(9.dp))
            FullButton(tr("char.resetPosition"), onClick = onResetPosition)
            Spacer(Modifier.height(15.dp))
        }

        ImportBox(
            uploading = state.uploadingModel,
            progress = state.modelUploadProgress,
            enabled = !state.uploadingModel && state.syncingModelId == null,
            onUploadZip = onUploadZip,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr("char.importDesc"),
            style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
            modifier = Modifier.fillMaxWidth(),
        )
        state.modelUsage?.let {
            Spacer(Modifier.height(4.dp))
            Text(
                text = trFormat("char.usage", it),
                style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (pack != null) {
            Spacer(Modifier.height(19.dp))
            val onDevice = state.syncedModelPacks.containsKey(pack.id)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (onDevice) Color(0x14D0597F) else Color(0x0DD0597F))
                    .border(1.dp, DangerInk.copy(alpha = if (onDevice) 0.35f else 0.18f), RoundedCornerShape(12.dp))
                    .clickable(enabled = onDevice && !busy) { confirmDeleteDevice = pack }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("char.deleteDeviceBtn"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (onDevice) DangerInk else DangerInk.copy(alpha = 0.45f),
                    ),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(9.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x14D0597F))
                    .border(1.dp, DangerInk.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .clickable(enabled = !busy) { confirmDeleteCloud = pack }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("char.deleteCloudBtn"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = DangerInk,
                    ),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    confirmDeleteDevice?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteDevice = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color(0xFFF9F7FA),
            title = {
                Text(
                    text = tr("char.deleteDeviceTitle"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = Ink,
                    ),
                )
            },
            text = {
                Text(
                    text = trFormat("char.deleteDeviceBody", target.name),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = InkSoft),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteDevice = null
                    onDeleteDeviceModel(target.id)
                }) {
                    Text(
                        text = tr("delete"),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = DangerInk,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDevice = null }) {
                    Text(
                        text = tr("cancel"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = InkSoft),
                    )
                }
            },
        )
    }

    confirmDeleteCloud?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteCloud = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color(0xFFF9F7FA),
            title = {
                Text(
                    text = tr("char.deleteCloudTitle"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = Ink,
                    ),
                )
            },
            text = {
                Text(
                    text = trFormat("char.deleteCloudBody", target.name),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = InkSoft),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteCloud = null
                    onDeleteCloudModel(target.id)
                }) {
                    Text(
                        text = tr("delete"),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = DangerInk,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCloud = null }) {
                    Text(
                        text = tr("cancel"),
                        style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = InkSoft),
                    )
                }
            },
        )
    }
}

@Composable
private fun ModelCard(
    index: Int,
    count: Int,
    pack: CloudModelPack,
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
            runCatching {
                BitmapFactory.decodeFile(file.absolutePath)
            }.getOrNull()
        } else null
    }

    Box(
        modifier = Modifier
            .widthIn(min = 240.dp)
            .height(260.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE6DEFF), Color(0xFFC9B4E3), Color(0xFF8E7CC0))
                )
            )
            .border(1.dp, Color(0x33624A82), RoundedCornerShape(22.dp))
            .clickable(enabled = !busy, onClick = onCardClick),
    ) {
        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = pack.name,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x15000000),
                                Color(0x00000000),
                                Color(0x55180E24),
                                Color(0xD9180E24),
                            ),
                        )
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(150.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0x66FFFFFF), Color(0x00FFFFFF))
                        ),
                        CircleShape,
                    ),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(count.coerceAtLeast(1)) { dot ->
                val current = dot == index
                Box(
                    modifier = Modifier
                        .size(if (current) 5.5.dp else 4.dp)
                        .background(if (current) Color(0xCCFFFFFF) else Color(0x66FFFFFF), CircleShape),
                )
            }
        }

        val badgeBg: Color
        val badgeText: String
        val badgeTextInk: Color
        when {
            active -> {
                badgeBg = LoadedGreen
                badgeText = tr("char.badgeLoaded")
                badgeTextInk = Color.White
            }
            synced -> {
                badgeBg = Color(0xE6FFFFFF)
                badgeText = tr("char.badgeOnDevice")
                badgeTextInk = Ink
            }
            else -> {
                badgeBg = Color(0x73FFFFFF)
                badgeText = tr("char.badgeCloud")
                badgeTextInk = Ink
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(badgeBg)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = badgeText,
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = badgeTextInk,
                ),
            )
        }

        val textShadow = if (previewBitmap != null) {
            Shadow(color = Color(0xB3000000), blurRadius = 8f)
        } else null
        val titleColor = if (previewBitmap != null) Color.White else Color(0xFF241329)
        val subColor = if (previewBitmap != null) Color(0xE6FFFFFF) else Color(0xFF3D2B4D).copy(alpha = 0.8f)

        Column(
            modifier = Modifier
                .align(if (previewBitmap != null) Alignment.BottomCenter else Alignment.Center)
                .padding(horizontal = 18.dp, vertical = if (previewBitmap != null) 14.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = pack.name,
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = titleColor,
                    shadow = textShadow,
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (synced) tr("char.onThisDevice") else tr("char.cloudModel"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontSize = 11.sp,
                        color = subColor,
                        shadow = textShadow,
                    ),
                )
                if (pack.byteSize > 0) {
                    Text(
                        text = "·",
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = subColor),
                    )
                    Text(
                        text = formatModelSize(pack.byteSize),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = subColor,
                            shadow = textShadow,
                        ),
                    )
                }
            }
        }
        if (previewBitmap == null && pack.byteSize > 0) {
            Text(
                text = formatModelSize(pack.byteSize),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = Color(0xFF3D2B4D).copy(alpha = 0.9f),
                ),
            )
        }
    }
}

@Composable
private fun CarouselPill(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFFEBE4FF))
            .border(1.dp, Color(0x4D8E7CC0), RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        style = TextStyle(
            fontFamily = SystemSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = Ink,
        ),
    )
}

@Composable
private fun StatusLine(state: AppState, pack: CloudModelPack) {
    val local = state.syncedModelPacks[pack.id]
    val loaded = local != null && state.activeModelId?.startsWith("${pack.id}:") == true
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(if (loaded) LoadedGreen else Color(0x59241329), CircleShape),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = when {
                loaded -> trFormat("char.statusLoaded", local.expressions.size, local.motionGroups.size)
                local != null -> tr("char.statusOnDevice")
                else -> tr("char.statusNotDevice")
            },
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FullButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) Color(0x8CFFFFFF) else Color(0x59FFFFFF))
            .border(1.dp, Color(0x26241329), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = SystemSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = if (enabled) Ink else InkSoft,
            ),
        )
        trailing?.invoke()
    }
}

@Composable
private fun ImportBox(
    uploading: Boolean,
    progress: Int,
    enabled: Boolean,
    onUploadZip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x2EFFFFFF))
            .border(
                1.dp,
                if (uploading) Color(0x80B98AD6) else Color(0x4D241329),
                RoundedCornerShape(16.dp),
            )
            .clickable(enabled = enabled, onClick = onUploadZip)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (uploading) {
            Text(
                text = trFormat("char.uploading", progress),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = Ink,
                ),
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = Accent,
                trackColor = Color(0x33241329),
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = tr("char.uploadNote"),
                style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Upload,
                contentDescription = null,
                tint = Ink.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = tr("char.importTitle"),
                style = TextStyle(
                    fontFamily = SystemSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = Ink,
                ),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = ".zip • Max 512.0 MB",
                style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpressionsTab(state: AppState, onToggleExpression: (String) -> Unit) {
    val local = state.activeModelId
        ?.let { id -> state.syncedModelPacks[id.substringBefore(':')] }
    Column(Modifier.fillMaxWidth()) {
        if (local == null) {
            Text(
                text = tr("char.expressionsEmpty"),
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
            return@Column
        }
        Text(
            text = trFormat("char.expressionsHint", state.activeExpressions.size),
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
        )
        Spacer(Modifier.height(11.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            local.expressions.forEach { name ->
                val selected = name in state.activeExpressions
                Text(
                    text = name,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) Color(0x2EE0D6FF) else Color(0x59FFFFFF))
                        .border(
                            1.dp,
                            if (selected) Color(0x80B98AD6) else Color(0x26241329),
                            RoundedCornerShape(999.dp),
                        )
                        .clickable { onToggleExpression(name) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 11.sp,
                        color = Ink,
                    ),
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = tr("char.expressionsNote"),
            style = TextStyle(
                fontFamily = SystemSans,
                fontSize = 10.sp,
                color = InkSoft.copy(alpha = 0.85f),
            ),
        )
    }
}

@Composable
private fun PoseTab(state: AppState) {
    val local = state.activeModelId
        ?.let { id -> state.syncedModelPacks[id.substringBefore(':')] }
    Column(Modifier.fillMaxWidth()) {
        if (local == null) {
            Text(
                text = tr("char.expressionsEmpty"),
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
            return@Column
        }
        Text(
            text = trFormat("char.poseCount", local.motionGroups.size),
            style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
        )
        Spacer(Modifier.height(11.dp))
        local.motionGroups.forEach { group ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(Color(0x59241329), CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = group,
                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = Ink),
                )
            }
            Spacer(Modifier.height(7.dp))
        }
        if (local.motionGroups.isEmpty()) {
            Text(
                text = tr("char.poseEmpty"),
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
        }
    }
}
