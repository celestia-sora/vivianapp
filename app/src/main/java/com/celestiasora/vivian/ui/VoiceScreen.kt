package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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

private val voiceLanguageOptions = listOf(
    Triple("global", "Global", "AUTO"),
    Triple("th", "Thai", "ไทย"),
    Triple("en", "English", "EN"),
    Triple("ja", "Japanese", "日本語"),
    Triple("ko", "Korean", "한국어"),
    Triple("zh", "Chinese", "中文"),
)

/** `Voice` panel — speech readability and the answering/reading language. */
@Composable
fun VoiceScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onLanguage: (String) -> Unit,
    onMuted: (Boolean) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        PanelHeader(
            eyebrow = "Vivian / Voice",
            title = "Voice",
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
            item(key = "readaloud") {
                Section("เสียงของ Vivian") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "อ่านข้อความออกเสียง",
                                style = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, color = Ink),
                            )
                            Text(
                                text = "ปิดไว้ได้ถ้าอยากคุยเงียบ ๆ",
                                style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                            )
                        }
                        Switch(
                            checked = !state.muted,
                            onCheckedChange = { onMuted(!it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Accent,
                                checkedBorderColor = Color(0x33241329),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0x33241329),
                                uncheckedBorderColor = Color(0x26241329),
                            ),
                        )
                    }
                }
            }
            item(key = "language") {
                Section("ภาษาพูดและคำตอบ") {
                    Text(
                        text = "เลือกภาษาที่ Vivian ใช้ตอบและอ่านออกเสียง",
                        style = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, color = InkSoft),
                    )
                    Spacer(Modifier.height(11.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        voiceLanguageOptions.forEach { (id, label, native) ->
                            VoiceChip(id, label, native, state.language, onLanguage)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceChip(
    id: String,
    label: String,
    native: String,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val isSelected = selected == id
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) Color(0xFFE0D6FF) else Color(0x73FFFFFF))
            .border(
                1.dp,
                if (isSelected) Color(0x80B98AD6) else Color(0x26241329),
                CircleShape,
            )
            .clickable { onSelect(id) }
            .padding(horizontal = 13.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = native,
            style = TextStyle(
                fontFamily = SystemSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = Ink,
            ),
        )
        Text(
            text = label,
            style = TextStyle(fontFamily = SystemSans, fontSize = 10.sp, color = InkSoft),
        )
    }
}
