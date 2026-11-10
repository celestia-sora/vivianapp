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
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.DangerInk
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans
import java.util.Locale

private val LoadedGreen = Color(0xFF22A06B)

/** Label for a byte count, shared with the Status panel. */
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

/**
 * `Character` panel — mirrors the web Model area: a Models / Expression /
 * Pose tab set, a carousel of cloud packages with a Loaded badge, texture
 * quality, zip import and the delete-both-sides action.
 */
@Composable
fun CharacterScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onRefreshModels: () -> Unit,
    onSyncModel: (String) -> Unit,
    onSelectModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onUploadZip: (Uri) -> Unit,
    onSetTextureQuality: (String) -> Unit,
    onToggleExpression: (String) -> Unit,
    onReloadModel: () -> Unit,
    onResetPosition: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onUploadZip)
    }

    Column(Modifier.fillMaxSize()) {
        PanelHeader(
            eyebrow = "Vivian / Character",
            title = "Character",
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
            item(key = "tabs") {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    listOf("Models", "Expression", "Pose").forEachIndexed { index, label ->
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
                        onDeleteModel = onDeleteModel,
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
    onSyncModel: (String) -> Unit,
    onSelectModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onUploadZip: () -> Unit,
    onSetTextureQuality: (String) -> Unit,
    onReloadModel: () -> Unit,
    onResetPosition: () -> Unit,
) {
    var carouselIndex by remember { mutableIntStateOf(0) }
    var expandedQuality by remember { mutableStateOf(false) }
    var confirmDeletePack by remember { mutableStateOf<CloudModelPack?>(null) }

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
                text = "ยังไม่มีแพ็กโมเดลในคลาวด์",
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
                // Card click = keep it loaded: sync first, select afterwards.
                onCardClick = {
                    state.syncedModelPacks[pack.id]?.let { localPack ->
                        val modelId = "${pack.id}:${localPack.manifestPath}"
                        if (state.activeModelId != modelId) onSelectModel(modelId)
                    } ?: onSyncModel(pack.id)
                },
            )
            Spacer(Modifier.height(13.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                CarouselPill("Prev", enabled = state.models.size > 1 && !busy) {
                    carouselIndex = (carouselIndex - 1 + state.models.size) % state.models.size
                }
                CarouselPill("Next", enabled = state.models.size > 1 && !busy) {
                    carouselIndex = (carouselIndex + 1) % state.models.size
                }
            }
            Spacer(Modifier.height(13.dp))
            StatusLine(state, pack)
            Spacer(Modifier.height(15.dp))
        }

        if (pack != null) {
            Text(
                text = "Texture quality",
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
            FullButton("Reload model", onClick = onReloadModel)
            Spacer(Modifier.height(9.dp))
            FullButton("Reset position & zoom", onClick = onResetPosition)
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
            text = "New imports are saved privately to cloud and cached on this device. Include the .model3.json, .moc3, textures and animation files.",
            style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
            modifier = Modifier.fillMaxWidth(),
        )
        state.modelUsage?.let {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Models + scenes: $it",
                style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (pack != null) {
            Spacer(Modifier.height(19.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x14D0597F))
                    .border(1.dp, DangerInk.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .clickable(enabled = !busy) { confirmDeletePack = pack }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Delete this package from cloud and this device",
                    style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = DangerInk),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    confirmDeletePack?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeletePack = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color(0xFFF9F7FA),
            title = {
                Text(
                    text = "ลบแพ็กโมเดล?",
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
                    text = "\"${target.name}\" จะถูกลบจากคลาวด์และจากเครื่องนี้ทันที ถ้ากำลังใช้อยู่ Vivian จะกลับไปเป็นโมเดลว่าง",
                    style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = InkSoft),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeletePack = null
                    onDeleteModel(target.id)
                }) {
                    Text(
                        text = "ลบ",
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
                TextButton(onClick = { confirmDeletePack = null }) {
                    Text(
                        text = "ยกเลิก",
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
            // Soft abstract portrait: layered orbs hint at the model artwork.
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

        // Page dots.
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

        // Badge.
        val badgeBg: Color
        val badgeText: String
        val badgeTextInk: Color
        when {
            active -> {
                badgeBg = LoadedGreen
                badgeText = "Loaded"
                badgeTextInk = Color.White
            }
            synced -> {
                badgeBg = Color(0xE6FFFFFF)
                badgeText = "On device"
                badgeTextInk = Ink
            }
            else -> {
                badgeBg = Color(0x73FFFFFF)
                badgeText = "Cloud"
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
                    text = if (synced) "On this device" else "Cloud model",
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
                loaded ->
                    "Live2D Loaded — ${local.expressions.size} expressions · ${local.motionGroups.size} motions"
                local != null -> "On this device — not loaded yet"
                else -> "Not on this device yet — tap the card to download"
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
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x8CFFFFFF))
            .border(1.dp, Color(0x26241329), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(fontFamily = SystemSans, fontSize = 12.5.sp, color = Ink),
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
                text = "อัปโหลดขึ้นคลาวด์… $progress%",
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
                text = "แพ็กจะถูกแบ่งเป็นชิ้น ๆ ส่งขึ้นคลาวด์ทีละ 16 MB",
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
                text = "เลือกไฟล์ .zip เพื่ออัปโหลดโมเดล",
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
                text = "ยังไม่มีโมเดลที่ใช้งานอยู่ — ไปที่แท็บ Models เพื่อเลือกโมเดลก่อนนะ",
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
            return@Column
        }
        Text(
            text = "เลือกอารมณ์ที่จะให้ Vivian อยู่ตอนโมเดลโหลด (${state.activeExpressions.size} อารมณ์)",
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
            text = "Vivian จะเรียกอารมณ์ที่เลือกไว้ทุกครั้งที่โมเดลนี้โหลด",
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
                text = "ยังไม่มีโมเดลที่ใช้งานอยู่ — ไปที่แท็บ Models เพื่อเลือกโมเดลก่อนนะ",
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
            return@Column
        }
        Text(
            text = "โมเดลนี้มี ${local.motionGroups.size} กลุ่มมูฟเมนต์",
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
                text = "โมเดลนี้ยังไม่มีไฟล์มูฟเมนต์ (.motion3.json)",
                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
            )
        }
    }
}
