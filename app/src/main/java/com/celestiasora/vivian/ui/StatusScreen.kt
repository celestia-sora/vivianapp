package com.celestiasora.vivian.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.ui.theme.Ink
import com.celestiasora.vivian.ui.theme.InkSoft
import com.celestiasora.vivian.ui.theme.SystemSans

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
            title = "Status",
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
                Section("บัญชี") {
                    StatusRow("ผู้ใช้", state.email.ifBlank { "เซสชันที่วางโทเคน" })
                    StatusRow("เซิร์ฟเวอร์", state.baseUrl.removePrefix("https://"))
                }
            }
            item(key = "counts") {
                Section("ข้อมูลที่ซิงก์กับคลาวด์") {
                    StatusRow("บทสนทนา", "${state.conversations.size} รายการในหน้านี้")
                    StatusRow("ความจำ", "${state.memories.size} ความจำ")
                    StatusRow("ฉาก", "${state.scenes.size} ฉาก")
                    StatusRow(
                        "ฉากที่ใช้งานอยู่",
                        state.scenes.find { it.id == state.activeSceneId }?.label ?: "ปิดฉากอยู่",
                    )
                }
            }
            item(key = "model") {
                Section("โมเดล Live2D") {
                    val pack = state.activeModelId?.let { id -> state.syncedModelPacks[id.substringBefore(':')] }
                    StatusRow(
                        "โมเดลที่ใช้งานอยู่",
                        pack?.name ?: "ยังไม่ได้เลือก",
                    )
                    val cloudBytes = state.models.sumOf { it.byteSize }
                    StatusRow(
                        "แพ็กในคลาวด์",
                        if (state.models.isEmpty()) "ไม่มีข้อมูล" else "${state.models.size} แพ็ก · ${formatModelSize(cloudBytes)}",
                    )
                    StatusRow(
                        "แพ็กบนเครื่องนี้",
                        if (state.syncedModelPacks.isEmpty()) "ยังไม่มี" else "${state.syncedModelPacks.size} แพ็ก",
                    )
                }
            }
            item(key = "note") {
                Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                    Text(
                        text = "ข้อมูลนี้อยู่บนอุปกรณ์และซิงก์กับบัญชีเดียวกันทุกแพลตฟอร์ม",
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
