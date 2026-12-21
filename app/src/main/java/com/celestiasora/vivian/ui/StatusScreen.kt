package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun StatusScreen(state: AppState, onBack: () -> Unit, onClose: () -> Unit) {
    val palette = webMobilePalette(state.themeMode)
    VivianSecondaryRoute(tr("title.status"), palette, onBack, onClose) {
        item(key = "account") {
            SecondaryCard(palette) {
                StatusTitle(tr("status.account"), palette)
                StatusRow(tr("status.user"), state.email.ifBlank { tr("status.tokenSession") }, palette)
                StatusRow(tr("status.server"), state.baseUrl.removePrefix("https://"), palette)
            }
        }
        item(key = "connections") {
            SecondaryCard(palette) {
                StatusTitle(tr("status.connections"), palette)
                ServiceRow(tr("status.vercel"), state.vercelStatus, palette)
                ServiceRow(tr("status.supabase"), state.supabaseStatus, palette)
                ServiceRow(tr("status.cloudflare"), state.cloudflareStatus, palette)
            }
        }
        item(key = "counts") {
            SecondaryCard(palette) {
                StatusTitle(tr("status.syncedData"), palette)
                StatusRow(tr("title.conversations"), trFormat("status.countOnPage", state.conversations.size), palette)
                StatusRow(tr("title.memories"), trFormat("status.memoryCount", state.memories.size), palette)
                StatusRow(tr("title.scenes"), trFormat("status.sceneCount", state.scenes.size), palette)
                StatusRow(tr("status.activeScene"),
                    state.scenes.find { it.id == state.activeSceneId }?.label ?: tr("status.sceneOff"), palette)
            }
        }
        item(key = "model") {
            SecondaryCard(palette) {
                StatusTitle(webCopy("Character models", "โมเดลตัวละคร", "キャラクターモデル", "캐릭터 모델", "角色模型"), palette)
                val pack = state.activeModelId?.let { id -> state.syncedModelPacks[id.substringBefore(':')] }
                StatusRow(tr("status.activeModel"), pack?.name ?: tr("status.noModel"), palette)
                val cloudBytes = state.models.sumOf { it.byteSize }
                StatusRow(tr("status.cloudPacks"),
                    if (state.models.isEmpty()) tr("status.noData")
                    else trFormat("status.packCount", state.models.size, formatModelSize(cloudBytes)), palette)
                StatusRow(tr("status.devicePacks"),
                    if (state.syncedModelPacks.isEmpty()) tr("status.noneYet")
                    else "${state.syncedModelPacks.size} · " + tr("char.onThisDevice"), palette)
            }
        }
        item(key = "note") {
            Text(tr("status.note"), Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 8.dp),
                style = webType(12, palette.muted), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun StatusTitle(label: String, palette: WebMobilePalette) {
    Text(label, style = webType(15, palette.accent, FontWeight.SemiBold))
}

@Composable
private fun StatusRow(label: String, value: String, palette: WebMobilePalette) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, Modifier.weight(1f), style = webType(13, palette.muted))
        Text(value, Modifier.weight(1.45f), style = webType(13, palette.fg, FontWeight.Medium),
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
    }
}

@Composable
private fun ServiceRow(label: String, service: CloudService, palette: WebMobilePalette) {
    val green = if (palette.dark) Color(0xFF8DDBAF) else Color(0xFF176849)
    val red = if (palette.dark) Color(0xFFFFADB8) else Color(0xFF9C294C)
    val color = when (service.status) { "ok" -> green; "down" -> red; else -> palette.muted }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = webType(13, palette.fg, FontWeight.Medium))
            service.detail?.takeIf(String::isNotBlank)?.let {
                Text(it, style = webType(12, palette.muted), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(tr(when (service.status) { "ok" -> "status.connected"; "down" -> "status.offline"; else -> "status.checking" }),
            style = webType(12, color, FontWeight.SemiBold), textAlign = TextAlign.End)
        if (service.status == "ok" || service.status == "down") {
            Box(Modifier.size(8.dp).background(color, CircleShape))
        } else {
            CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.7.dp, color = palette.accent)
        }
    }
}
