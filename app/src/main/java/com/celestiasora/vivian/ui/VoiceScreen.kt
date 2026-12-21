package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val voiceLanguageOptions = listOf(
    Triple("global", "Global", "AUTO"),
    Triple("th", "Thai", "ไทย"),
    Triple("en", "English", "EN"),
    Triple("ja", "Japanese", "日本語"),
    Triple("ko", "Korean", "한국어"),
    Triple("zh", "Chinese", "中文"),
)

@Composable
fun VoiceScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onLanguage: (String) -> Unit,
    onMuted: (Boolean) -> Unit,
) {
    val palette = webMobilePalette(state.themeMode)
    val haptic = LocalHapticFeedback.current
    VivianSecondaryRoute(tr("title.voice"), palette, onBack, onClose) {
        item(key = "readaloud") {
            SecondaryCard(palette) {
                Text(tr("voice.vivianVoice"), style = webType(15, palette.accent, FontWeight.SemiBold))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("voice.readAloud"), style = webType(15, palette.fg, FontWeight.Medium))
                        Text(webCopy(
                            "Speak replies in Companion. Chat stays text-only.",
                            "อ่านคำตอบใน Companion ออกเสียง ส่วนแชตจะแสดงเป็นข้อความเท่านั้น",
                            "Companion の返信を読み上げます。チャットはテキストのみです。",
                            "Companion 답변을 읽어 줘요. 채팅은 텍스트만 표시돼요.",
                            "朗读 Companion 的回复。聊天仅显示文字。",
                        ), style = webType(13, palette.muted))
                    }
                    val voicePress = rememberVivianControlPress()
                    Switch(
                        modifier = voicePress.visual, interactionSource = voicePress.interactions,
                        checked = !state.muted,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            voicePress.bounce()
                            onMuted(!it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.bg,
                            checkedTrackColor = palette.accent,
                            uncheckedThumbColor = palette.muted,
                            uncheckedTrackColor = palette.subtle,
                            uncheckedBorderColor = palette.border,
                        ),
                    )
                }
            }
        }
        item(key = "language") {
            SecondaryCard(palette) {
                Text(tr("voice.langSection"), style = webType(15, palette.accent, FontWeight.SemiBold))
                Text(tr("voice.langHint"), style = webType(13, palette.muted))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    voiceLanguageOptions.forEach { (id, label, native) ->
                        VoiceChip(label, native, state.language == id, palette) { onLanguage(id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceChip(label: String, native: String, chosen: Boolean, palette: WebMobilePalette, action: () -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    VivianGrowthAction(action, Modifier.size(width = 84.dp, height = 55.dp).semantics { selected = chosen }) {
        Column(
            Modifier.fillMaxSize().background(if (chosen) palette.highlight else palette.subtle, shape)
                .border(1.dp, if (chosen) palette.accent else palette.border, shape),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(native, style = webType(14, if (chosen) palette.accent else palette.fg, FontWeight.SemiBold))
            Text(label, style = webType(12, palette.muted))
        }
    }
}
