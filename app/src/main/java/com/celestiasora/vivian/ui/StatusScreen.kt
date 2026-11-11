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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.ui.theme.Accent
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans

private val ServiceGreen = Color(0xFF22A06B)
private val ServiceRed = Color(0xFFD0597F)

/** `Status` panel — a quick, honest overview of what Vivian is holding. */
@Composable
fun StatusScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PanelHeader(
            eyebrow = "Vivian / Status",
            title = tr("title.status"),
            onBack = onBack,
            onClose = onClose,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 15.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "account") {
                Section(tr("status.account")) {
                    StatusRow(tr("status.user"), state.email.ifBlank { tr("status.tokenSession") })
                    StatusRow(tr("status.server"), state.baseUrl.removePrefix("https://"))
                }
            }
            item(key = "connections") {
                Section(tr("status.connections")) {
                    ServiceRow(tr("status.vercel"), state.vercelStatus)
                    ServiceRow(tr("status.supabase"), state.supabaseStatus)
                    ServiceRow(tr("status.cloudflare"), state.cloudflareStatus)
                }
            }
            item(key = "counts") {
                Section(tr("status.syncedData")) {
                    StatusRow(
                        tr("title.conversations"),
                        trFormat("status.countOnPage", state.conversations.size),
                    )
                    StatusRow(tr("title.memories"), trFormat("status.memoryCount", state.memories.size))
                    StatusRow(tr("title.scenes"), trFormat("status.sceneCount", state.scenes.size))
                    StatusRow(
                        tr("status.activeScene"),
                        state.scenes.find { it.id == state.activeSceneId }?.label ?: tr("status.sceneOff"),
                    )
                }
            }
            item(key = "model") {
                Section(tr("status.live2d")) {
                    val pack = state.activeModelId?.let { id -> state.syncedModelPacks[id.substringBefore(':')] }
                    StatusRow(tr("status.activeModel"), pack?.name ?: tr("status.noModel"))
                    val cloudBytes = state.models.sumOf { it.byteSize }
                    StatusRow(
                        tr("status.cloudPacks"),
                        if (state.models.isEmpty()) tr("status.noData")
                        else trFormat("status.packCount", state.models.size, formatModelSize(cloudBytes)),
                    )
                    StatusRow(
                        tr("status.devicePacks"),
                        if (state.syncedModelPacks.isEmpty()) tr("status.noneYet")
                        else "${state.syncedModelPacks.size} · " + tr("char.onThisDevice"),
                    )
                }
            }
            item(key = "note") {
                Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                    Text(
                        text = tr("status.note"),
                        style = TextStyle(
                            fontFamily = SystemSans,
                            fontSize = 10.sp,
                            color = InkSoft.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
            )
        }
        Spacer(Modifier.height(0.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = SystemSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = Ink,
            ),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** One cloud service: colored dot + state text (checking / connected / offline). */
@Composable
private fun ServiceRow(label: String, service: com.celestiasora.vivian.ui.CloudService) {
    val okGreen = ServiceGreen
    val downRed = ServiceRed
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, color = InkSoft),
            )
        }
        service.detail?.takeIf { it.isNotBlank() }?.let { detail ->
            Text(
                text = detail,
                style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
                modifier = Modifier.padding(end = 8.dp),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        when (service.status) {
            "ok" -> {
                Text(
                    text = tr("status.connected"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = okGreen,
                    ),
                )
                Spacer(Modifier.width(7.dp))
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(okGreen)
                )
            }
            "down" -> {
                Text(
                    text = tr("status.offline"),
                    style = TextStyle(
                        fontFamily = SystemSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = downRed,
                    ),
                )
                Spacer(Modifier.width(7.dp))
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(downRed)
                )
            }
            else -> {
                Text(
                    text = tr("status.checking"),
                    style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                )
                Spacer(Modifier.width(7.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(9.dp),
                    strokeWidth = 1.6.dp,
                    color = Accent,
                )
            }
        }
    }
}
