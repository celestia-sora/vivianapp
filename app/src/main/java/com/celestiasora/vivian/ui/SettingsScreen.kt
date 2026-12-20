package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.BuildConfig
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.ui.theme.BorderInkSoft
import com.celestiasora.vivian.ui.theme.Itim
import com.celestiasora.vivian.ui.theme.SystemSans

private data class SettingsColors(
    val background: Color, val row: Color, val foreground: Color, val muted: Color,
    val border: Color, val accent: Color, val accentInk: Color, val popup: Color,
    val danger: Color, val offTrack: Color,
)

private val LightSettings = SettingsColors(
    Color(0xFFFCF6FA), Color(0xFFFDF9FC), Color(0xFF251921), Color(0xFF65515F),
    Color(0xFFDCCED7), Color(0xFFF2C6DC), Color(0xFF421F36), Color(0xFFFFF9FD),
    Color(0xFF9D2F52), Color(0xFFE6D6E0),
)

private val DarkSettings = SettingsColors(
    Color(0xFF19191B), Color(0xFF232325), Color(0xFFF8F2F6), Color(0xFFC5B8C1),
    Color(0xFF494449), Color(0xFFF5C4DC), Color(0xFF261825), Color(0xFF302E32),
    Color(0xFFFF9AB9), Color(0xFF4D414C),
)

private val RowShape = RoundedCornerShape(24.dp)
private val ControlShape = RoundedCornerShape(17.dp)

@Composable
private fun words(en: String, th: String, ja: String, ko: String, zh: String): String =
    when (LocalUiLang.current) {
        UiLang.EN -> en
        UiLang.TH -> th
        UiLang.JA -> ja
        UiLang.KO -> ko
        UiLang.ZH -> zh
    }

@Composable
fun SettingsScreen(
    state: AppState,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onLanguage: (String) -> Unit,
    onMuted: (Boolean) -> Unit,
    onSaveInstructions: (String) -> Unit,
    onSetBaseUrl: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onReset: () -> Unit,
    onSignOut: () -> Unit,
    onThemeMode: ((ThemeMode) -> Unit)? = null,
    onPlugins: (() -> Unit)? = null,
    onStorage: (() -> Unit)? = null,
    onCall: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val locale = rememberNativeAppLanguageSetting()
    val isDark = state.themeMode == ThemeMode.DARK || (state.themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    val colors = if (isDark) DarkSettings else LightSettings
    var instructions by remember { mutableStateOf(state.customInstructions) }
    var baseUrl by remember { mutableStateOf(state.baseUrl) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var advanced by remember { mutableStateOf(false) }

    LaunchedEffect(state.customInstructions) { instructions = state.customInstructions }
    LaunchedEffect(state.baseUrl) { baseUrl = state.baseUrl }

    val lang = LocalUiLang.current
    val font = if (lang == UiLang.TH) Itim else SystemSans
    val appLanguage = words("App language", "ภาษาแอป", "アプリの言語", "앱 언어", "应用语言")
    val replyLanguage = words("Reply language", "ภาษาที่ Vivian ตอบ", "返信の言語", "답장 언어", "回复语言")
    val darkMode = words("Dark mode", "โหมดมืด", "ダークモード", "다크 모드", "深色模式")
    val darkHelp = words("Use a dark background in the app", "ใช้พื้นหลังโทนเข้มในแอป", "アプリの背景を暗くする", "앱 배경을 어둡게 바꿔요", "在应用中使用深色背景")
    val appHelp = words("Changes the menus, not Vivian’s replies.", "เปลี่ยนภาษาเมนู โดยไม่กระทบภาษาที่ Vivian ใช้ตอบ", "メニューだけが変わり、Vivian の返信には影響しません。", "메뉴 언어만 바꾸고 Vivian의 답장에는 영향이 없어요.", "只改变菜单语言，不影响 Vivian 的回复。")
    val replyHelp = words("Set how Vivian replies. Mixed follows your language mix.", "เลือกภาษาที่ Vivian ใช้ตอบ โหมดผสมจะตามภาษาที่คุณใช้", "Vivian が返信する言語を設定します。ミックスでは話し方に合わせます。", "Vivian이 답장할 언어예요. 혼합은 사용한 언어에 맞춰요.", "设置 Vivian 的回复语言。混合模式会跟随你使用的语言。")
    val system = words("Device default", "ภาษาของเครื่อง", "端末の設定", "기기 기본값", "设备默认")
    val mixed = words("Mixed", "ผสม", "ミックス", "혼합", "混合")
    val languages = supportedNativeLanguages.map { it to uiLangFor(it).nativeName }
    val appearance = words("Appearance", "รูปลักษณ์", "外観", "화면 스타일", "外观")
    val general = words("General", "ทั่วไป", "一般", "일반", "通用")
    val plugins = words("Plugins", "ปลั๊กอิน", "プラグイン", "플러그인", "插件")
    val storage = words("Storage", "พื้นที่จัดเก็บ", "ストレージ", "저장 공간", "存储")
    val storageHelp = words("Check how much cloud space you’re using.", "ดูพื้นที่บนคลาวด์ที่ใช้อยู่", "クラウド容量の使用状況を確認します。", "클라우드 사용량을 확인해요.", "查看已使用的云存储空间。")
    val advancedLabel = words("Advanced settings", "ตั้งค่าขั้นสูง", "詳細設定", "고급 설정", "高级设置")
    val muteLabel = words("Mute Vivian", "ปิดเสียง Vivian", "Vivian をミュート", "Vivian 음소거", "静音 Vivian")

    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.widthIn(max = 720.dp).fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 17.dp, vertical = 5.dp)) {
            Row(Modifier.align(Alignment.CenterStart)) {
                SettingsIcon(Icons.AutoMirrored.Rounded.ArrowBack, tr("back"), colors, onBack)
            }
            Text(
                tr("title.settings"),
                Modifier.align(Alignment.Center).padding(horizontal = if (onCall == null) 60.dp else 99.dp),
                style = TextStyle(color = colors.foreground, fontFamily = font, fontSize = 21.sp, fontWeight = FontWeight.Bold),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                SettingsIcon(Icons.Rounded.Menu, tr("title.menu"), colors, onClose)
                if (onCall != null) SettingsIcon(Icons.Rounded.Phone, words("Call Vivian", "โทรหา Vivian", "Vivian に電話", "Vivian에게 전화", "呼叫 Vivian"), colors, onCall)
            }
        }

        LazyColumn(
            Modifier.widthIn(max = 720.dp).fillMaxWidth().weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 25.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("appearance") { SettingsCaption(appearance, colors, font) }
            if (onThemeMode != null) {
                item("dark") {
                    Column {
                        SettingsToggle(darkMode, isDark, colors, font) { onThemeMode(if (it) ThemeMode.DARK else ThemeMode.LIGHT) }
                        SettingsHelp(darkHelp, colors, font)
                    }
                }
            }
            item("general") { SettingsCaption(general, colors, font) }
            item("app-language") {
                Column {
                    SettingsRow(appLanguage, colors, font) {
                        LanguageMenu(appLanguage, locale.value, listOf("system" to system) + languages, colors, font) {
                            locale.value = it
                            saveNativeAppLanguage(context, it)
                        }
                    }
                    SettingsHelp(appHelp, colors, font)
                }
            }
            item("reply-language") {
                Column {
                    SettingsRow(replyLanguage, colors, font) {
                        LanguageMenu(replyLanguage, state.language, listOf("global" to mixed) + languages, colors, font, onLanguage)
                    }
                    SettingsHelp(replyHelp, colors, font)
                }
            }
            if (onPlugins != null) item("plugins") {
                SettingsRow(plugins, colors, font, onPlugins) { SettingsChevron(colors) }
            }
            if (onStorage != null) item("storage") {
                Column {
                    SettingsRow(storage, colors, font, onStorage) { SettingsChevron(colors) }
                    SettingsHelp(storageHelp, colors, font)
                }
            }
            item("update") {
                Column {
                    SettingsRow(tr("set.checkUpdates"), colors, font, if (state.checkingUpdates) null else onCheckUpdates) {
                        if (state.checkingUpdates) CircularProgressIndicator(Modifier.size(18.dp), color = colors.foreground, strokeWidth = 2.dp)
                        else SettingsChevron(colors)
                    }
                    SettingsHelp(trFormat("set.versionLabel", BuildConfig.VERSION_NAME), colors, font)
                }
            }
            item("account-label") { SettingsCaption(tr("status.account"), colors, font) }
            item("account") {
                Column {
                    SettingsRow(tr("set.signOut"), colors, font, { confirmSignOut = true }) { SettingsChevron(colors) }
                    SettingsHelp(state.email.ifBlank { tr("status.tokenSession") }, colors, font)
                }
            }
            item("advanced") {
                SettingsRow(advancedLabel, colors, font, { advanced = !advanced }) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.muted)
                }
            }
            if (advanced) {
                item("mute") { SettingsToggle(muteLabel, state.muted, colors, font, onMuted) }
                item("instructions") {
                    SettingsEditor(instructions, { if (it.length <= 2000) instructions = it }, tr("set.instructions"),
                        tr("set.instructionsHint"), colors, font, !state.savingInstructions && instructions.trim() != state.customInstructions.trim(),
                        { onSaveInstructions(instructions) }, false)
                }
                item("server") {
                    SettingsEditor(baseUrl, { baseUrl = it }, tr("set.server"), tr("set.serverHttpNote"),
                        colors, font, baseUrl.isNotBlank() && baseUrl.trim() != state.baseUrl, { onSetBaseUrl(baseUrl) }, true)
                }
                item("reset") {
                    SettingsRow(tr("set.resetBtn"), colors, font, if (state.resetting) null else ({ confirmReset = true })) {
                        if (state.resetting) CircularProgressIndicator(Modifier.size(18.dp), color = colors.danger, strokeWidth = 2.dp)
                        else SettingsChevron(colors)
                    }
                }
            }
        }
    }

    if (confirmReset) {
        SettingsDialog(tr("set.resetTitle"), tr("set.resetBody"), tr("set.resetConfirm"), colors, font,
            { confirmReset = false; onReset() }, { confirmReset = false })
    }
    if (confirmSignOut) {
        SettingsDialog(tr("set.signOutTitle"), tr("set.signOutBody"), tr("set.signOutConfirm"), colors, font,
            { confirmSignOut = false; onSignOut() }, { confirmSignOut = false })
    }
}

@Composable
private fun SettingsIcon(icon: ImageVector, description: String, colors: SettingsColors, action: () -> Unit) {
    IconButton(onClick = action, modifier = Modifier.size(44.dp).background(colors.row, CircleShape).border(1.dp, colors.border, CircleShape)) {
        Icon(icon, description, tint = colors.foreground)
    }
}

@Composable
private fun SettingsCaption(text: String, colors: SettingsColors, font: androidx.compose.ui.text.font.FontFamily) {
    Text(text, Modifier.padding(start = 15.dp, top = 7.dp),
        style = TextStyle(color = colors.muted, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.Medium))
}

@Composable
private fun SettingsHelp(text: String, colors: SettingsColors, font: androidx.compose.ui.text.font.FontFamily) {
    Text(text, Modifier.padding(start = 15.dp, end = 12.dp, top = 8.dp),
        style = TextStyle(color = colors.muted, fontFamily = font, fontSize = 14.sp, lineHeight = 21.sp))
}

@Composable
private fun SettingsChevron(colors: SettingsColors) {
    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.muted, modifier = Modifier.size(20.dp))
}

@Composable
private fun SettingsRow(
    title: String, colors: SettingsColors, font: androidx.compose.ui.text.font.FontFamily,
    onClick: (() -> Unit)? = null,
    control: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RowShape).background(colors.row)
            .border(1.dp, colors.border, RowShape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 15.dp, end = 13.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, Modifier.weight(1f),
            style = TextStyle(color = colors.foreground, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
        control()
    }
}

@Composable
private fun SettingsToggle(
    title: String, checked: Boolean, colors: SettingsColors, font: androidx.compose.ui.text.font.FontFamily,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RowShape).background(colors.row)
            .border(1.dp, colors.border, RowShape).toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, Modifier.weight(1f),
            style = TextStyle(color = colors.foreground, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
        Switch(checked, onCheckedChange = null, colors = SwitchDefaults.colors(
            checkedThumbColor = colors.accentInk, checkedTrackColor = colors.accent,
            uncheckedThumbColor = colors.foreground, uncheckedTrackColor = colors.offTrack,
            uncheckedBorderColor = colors.border,
        ))
    }
}

@Composable
private fun LanguageMenu(
    description: String, selected: String, options: List<Pair<String, String>>,
    colors: SettingsColors, font: androidx.compose.ui.text.font.FontFamily, onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = options.firstOrNull { it.first == selected }?.second ?: options.first().second
    Box {
        Row(
            Modifier.heightIn(min = 44.dp).clip(ControlShape).background(colors.popup)
                .border(1.dp, colors.border, ControlShape).clickable(role = Role.Button) { expanded = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(selectedName, Modifier.widthIn(max = 112.dp), style = TextStyle(color = colors.foreground, fontFamily = font, fontSize = 15.sp),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Rounded.KeyboardArrowDown, description, tint = colors.muted, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = colors.popup, shape = ControlShape) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = TextStyle(color = colors.foreground, fontFamily = font, fontSize = 15.sp)) },
                    onClick = { expanded = false; onSelect(key) },
                    trailingIcon = if (key == selected) ({ Icon(Icons.Rounded.Check, null, tint = colors.foreground) }) else null,
                )
            }
        }
    }
}

@Composable
private fun SettingsEditor(
    text: String, onChange: (String) -> Unit, label: String, hint: String, colors: SettingsColors,
    font: androidx.compose.ui.text.font.FontFamily, enabled: Boolean, onSave: () -> Unit, singleLine: Boolean,
) {
    Column(Modifier.fillMaxWidth().background(colors.row, RowShape).border(1.dp, colors.border, RowShape).padding(13.dp)) {
        Text(label, style = TextStyle(color = colors.foreground, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.height(5.dp))
        Text(hint, style = TextStyle(color = colors.muted, fontFamily = font, fontSize = 13.sp, lineHeight = 18.sp))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            text, onChange, modifier = Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = singleLine,
            minLines = if (singleLine) 1 else 3, shape = ControlShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.foreground, unfocusedTextColor = colors.foreground,
                focusedBorderColor = colors.accent, unfocusedBorderColor = colors.border,
                focusedLabelColor = colors.muted, unfocusedLabelColor = colors.muted,
            ),
        )
        if (!singleLine) Text(text.length.toString() + " / 2000", style = TextStyle(color = colors.muted, fontFamily = font, fontSize = 12.sp))
        TextButton(onClick = onSave, enabled = enabled, modifier = Modifier.align(Alignment.End)) {
            Text(tr("save"), color = if (enabled) colors.foreground else colors.muted, fontFamily = font)
        }
    }
}

@Composable
private fun SettingsDialog(
    title: String, body: String, action: String, colors: SettingsColors, font: androidx.compose.ui.text.font.FontFamily,
    confirm: () -> Unit, dismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = dismiss, shape = RowShape, containerColor = colors.popup,
        title = { Text(title, color = colors.foreground, fontFamily = font) },
        text = { Text(body, color = colors.muted, fontFamily = font) },
        confirmButton = { TextButton(confirm) { Text(action, color = colors.danger, fontFamily = font) } },
        dismissButton = { TextButton(dismiss) { Text(tr("cancel"), color = colors.foreground, fontFamily = font) } },
    )
}

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        SectionLabel(title)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x80FFFFFF))
                .border(1.dp, BorderInkSoft, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 13.dp),
        ) { content() }
    }
}
