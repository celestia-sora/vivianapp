package com.celestiasora.vivian.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.ui.theme.Blush
import com.celestiasora.vivian.ui.theme.Lavender
import com.celestiasora.vivian.ui.theme.Mint
import com.celestiasora.vivian.ui.theme.Orchid
import com.celestiasora.vivian.ui.theme.Plum
import com.celestiasora.vivian.ui.theme.PlumDeep

private data class LanguageOption(val code: String, val label: String, val native: String)

private val LANGUAGE_OPTIONS = listOf(
    LanguageOption("global", "Global", "AUTO"),
    LanguageOption("th", "Thai", "ไทย"),
    LanguageOption("en", "English", "EN"),
    LanguageOption("ja", "Japanese", "日本語"),
    LanguageOption("ko", "Korean", "한국어"),
    LanguageOption("zh", "Chinese", "中文"),
)

@Composable
fun SettingsScreen(
    state: AppState,
    onBack: () -> Unit,
    onLanguage: (String) -> Unit,
    onMuted: (Boolean) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onSaveInstructions: (String) -> Unit,
    onSetBaseUrl: (String) -> Unit,
    onReset: () -> Unit,
    onSignOut: () -> Unit,
) {
    var instructions by remember { mutableStateOf(state.customInstructions) }
    var baseUrl by remember { mutableStateOf(state.baseUrl) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }

    LaunchedEffect(state.customInstructions) {
        if (!state.savingInstructions && state.customInstructions != instructions) {
            instructions = state.customInstructions
        }
    }
    LaunchedEffect(state.baseUrl) { baseUrl = state.baseUrl }

    Box(Modifier.fillMaxSize()) {
        StageBackground(scene = null, showScene = false)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "bar") {
                VivianTopBar(
                    title = "ตั้งค่า",
                    subtitle = state.email.ifBlank { "บัญชี Vivian" },
                    onBack = onBack,
                )
            }

            item(key = "account") {
                SettingsSection("บัญชี") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(Lavender.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.email.take(1).uppercase().ifBlank { "V" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = state.email.ifBlank { "เซสชันที่วางโทเคน" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "เข้าสู่ระบบอยู่",
                                style = MaterialTheme.typography.labelMedium,
                                color = readableAccent(Mint),
                            )
                        }
                        OutlinedButton(
                            onClick = { confirmSignOut = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "ออก",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "voice") {
                SettingsSection("เสียงของ Vivian") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "อ่านข้อความออกเสียง",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "ปิดไว้ได้ถ้าอยากคุยเงียบ ๆ",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = !state.muted,
                            onCheckedChange = { onMuted(!it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Plum,
                                checkedTrackColor = Lavender,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                            ),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "ภาษาพูดและคำตอบ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LANGUAGE_OPTIONS.forEach { option ->
                            LanguageChip(
                                option = option,
                                selected = state.language == option.code,
                                onClick = { onLanguage(option.code) },
                            )
                        }
                    }
                }
            }

            item(key = "appearance") {
                SettingsSection("รูปลักษณ์") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeOption(
                            label = "มืด",
                            icon = Icons.Rounded.DarkMode,
                            selected = state.themeMode == ThemeMode.DARK,
                            modifier = Modifier.weight(1f),
                        ) { onTheme(ThemeMode.DARK) }
                        ThemeOption(
                            label = "สว่าง",
                            icon = Icons.Rounded.LightMode,
                            selected = state.themeMode == ThemeMode.LIGHT,
                            modifier = Modifier.weight(1f),
                        ) { onTheme(ThemeMode.LIGHT) }
                        ThemeOption(
                            label = "ระบบ",
                            icon = Icons.Rounded.SettingsBrightness,
                            selected = state.themeMode == ThemeMode.SYSTEM,
                            modifier = Modifier.weight(1f),
                        ) { onTheme(ThemeMode.SYSTEM) }
                    }
                }
            }

            item(key = "instructions") {
                SettingsSection("คำสั่งเฉพาะตัว") {
                    Text(
                        text = "บอก Vivian ว่าควรพูดคุยกับคุณแบบไหน — มีผลกับการตอบทุกครั้ง",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { if (it.length <= 2_000) instructions = it },
                        placeholder = { Text("เช่น เรียกฉันว่าฮัทโอะ พูดตรง ๆ ไม่ต้องหวานมาก") },
                        minLines = 4,
                        maxLines = 9,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${instructions.length}/2000",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (instructions.length > 1_900) readableAccent(Blush) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { onSaveInstructions(instructions) },
                            enabled = !state.savingInstructions && instructions.trim() != state.customInstructions.trim(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Lavender,
                                contentColor = Plum,
                            ),
                        ) {
                            if (state.savingInstructions) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Plum,
                                )
                            } else {
                                Text("บันทึก", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            item(key = "server") {
                SettingsSection("เซิร์ฟเวอร์") {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Vivian API") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ค่าเริ่มต้น: vivianlabs.vercel.app",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { onSetBaseUrl(baseUrl) },
                            enabled = baseUrl.trim() != state.baseUrl,
                        ) {
                            Text("ใช้ที่อยู่นี้", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        text = "ใช้ http ได้เฉพาะ localhost / 10.0.2.2 สำหรับทดสอบ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }

            item(key = "danger") {
                SettingsSection("รีเซ็ต") {
                    Text(
                        text = "ลบความทรงจำ บทสนทนา และฉากทั้งหมด แล้วเริ่มต้นใหม่กับ Vivian",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        enabled = !state.resetting,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Blush.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.resetting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = readableAccent(Blush),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = readableAccent(Blush),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("รีเซ็ต Vivian", color = readableAccent(Blush))
                        }
                    }
                }
            }

            item(key = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Vivian for Android · 1.0.0",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                    Text(
                        text = "ข้อมูลความทรงจำซิงก์กับเว็บและเดสก์ท็อป",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("รีเซ็ต Vivian?") },
            text = {
                Text("ความทรงจำ บทสนทนาบนคลาวด์ และฉากจะหายถาวร การกระทำนี้ย้อนกลับไม่ได้")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onReset()
                }) {
                    Text("รีเซ็ต", color = readableAccent(Blush))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("ยกเลิก", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("ออกจากระบบ?") },
            text = { Text("ประวัติแชทในเครื่องจะถูกลบ แต่ความทรงจำบนคลาวด์ยังอยู่") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    onSignOut()
                }) {
                    Text("ออกจากระบบ", color = readableAccent(Blush))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) {
                    Text("ยกเลิก", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        SectionLabel(title)
        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp)) { content() }
        }
    }
}

@Composable
private fun LanguageChip(option: LanguageOption, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Lavender.copy(alpha = 0.92f) else glassFill(0.07f),
        border = BorderStroke(
            1.dp,
            if (selected) Color.Transparent else glassBorder(),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = option.native,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Plum else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = option.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Plum.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ThemeOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Lavender.copy(alpha = 0.14f) else glassFill(0.05f),
        border = BorderStroke(
            1.dp,
            if (selected) Lavender.copy(alpha = 0.65f) else glassBorder(),
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
