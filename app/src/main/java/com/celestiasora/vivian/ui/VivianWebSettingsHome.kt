package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.BuildConfig
import com.celestiasora.vivian.data.ThemeMode

private val WebSettingShape = RoundedCornerShape(24.dp)
private enum class WebSettingsDialog { About, Reset, SignOut }

@Composable
internal fun VivianWebSettingsHome(
    state: AppState,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onReplyLanguage: (String) -> Unit,
    onPlugins: () -> Unit,
    onStorage: () -> Unit,
    onCheckUpdates: () -> Unit,
    onSaveInstructions: (String) -> Unit,
    onReset: () -> Unit,
    onSignOut: () -> Unit,
    onCall: (() -> Unit)? = null,
    onAccount: (() -> Unit)? = null,
    openPersonality: Boolean = false,
) {
    val palette = webMobilePalette(state.themeMode)
    val haptic = rememberH()
    val context = LocalContext.current
    val appLocale = rememberNativeAppLanguageSetting()
    val languages = supportedNativeLanguages.map { it to uiLangFor(it).nativeName }
    val device = webCopy("Device default", "ตามภาษาเครื่อง", "端末の設定", "기기 기본값", "跟随设备")
    val mixed = webCopy("Mixed", "ผสมภาษา", "ミックス", "혼합", "混合")
    val appearance = webCopy("Appearance", "รูปลักษณ์", "外観", "화면 모드", "外观")
    val dark = webCopy("Dark mode", "โหมดมืด", "ダークモード", "다크 모드", "深色模式")
    val app = webCopy("App language", "ภาษาแอป", "アプリの言語", "앱 언어", "应用语言")
    val reply = webCopy("Reply language", "ภาษาที่ Vivian ตอบ", "返信言語", "답변 언어", "回复语言")
    val plugins = webCopy("Plugins", "ปลั๊กอิน", "プラグイン", "플러그인", "插件")
    val storage = webCopy("Storage", "พื้นที่จัดเก็บ", "ストレージ", "저장 공간", "存储空间")
    val about = webCopy("About Vivian", "เกี่ยวกับ Vivian", "Vivian について", "Vivian 정보", "关于 Vivian")
    val drawer = webCopy("Open menu", "เปิดเมนู", "メニューを開く", "메뉴 열기", "打开菜单")
    val call = webCopy("Call Vivian", "โทรหา Vivian", "Vivian に電話", "Vivian에게 전화", "呼叫 Vivian")
    var dialog by rememberSaveable { mutableStateOf<WebSettingsDialog?>(null) }
    var instructions by rememberSaveable { mutableStateOf(state.customInstructions) }
    LaunchedEffect(state.customInstructions) { instructions = state.customInstructions }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val personalityIndex = if (onAccount == null) 9 else 10
    LaunchedEffect(openPersonality) { if (openPersonality) listState.scrollToItem(personalityIndex) }

    Column(Modifier.fillMaxSize().background(palette.bg).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
            WebMobileHeader(tr("title.settings"), palette,
                leading = { WebRoundControl(WebGlyph.Back, tr("back"), palette, onBack) },
                trailing = {
                    WebRoundControl(WebGlyph.Menu, drawer, palette, onOpenDrawer)
                    if (onCall != null) WebRoundControl(WebGlyph.Phone, call, palette, onCall)
                },
            )
        }
        LazyColumn(state = listState, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)) {
            item("appearance") { WebSettingsHeading(appearance, palette) }
            item("dark") {
                Column {
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(WebSettingShape).background(palette.surface)
                        .border(1.dp, palette.border, WebSettingShape)
                        .toggleable(palette.dark, role = Role.Switch) {
                            haptic(H.Light)
                            onThemeChange(if (it) ThemeMode.DARK else ThemeMode.LIGHT)
                        }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(dark, style = webType(17, palette.fg, FontWeight.SemiBold), modifier = Modifier.weight(1f))
                        Box(Modifier.size(52.dp, 30.dp).background(if (palette.dark) palette.accent else palette.track, CircleShape)
                            .padding(4.dp), contentAlignment = if (palette.dark) Alignment.CenterEnd else Alignment.CenterStart) {
                            Box(Modifier.size(22.dp).background(if (palette.dark) palette.bg else palette.surface, CircleShape))
                        }
                    }
                    WebSettingsHelp(webCopy("Use a dark background in the app", "ใช้พื้นหลังโทนเข้มในแอป", "アプリの背景を暗くします",
                        "앱에 어두운 배경을 사용해요", "在应用中使用深色背景"), palette)
                }
            }
            item("general") { WebSettingsHeading(webCopy("General", "ทั่วไป", "一般", "일반", "通用"), palette) }
            item("app-language") {
                Column {
                    WebSettingsRow(app, palette, control = {
                        WebSettingLanguage(app, appLocale.value, listOf("system" to device) + languages, palette) {
                            appLocale.value = it
                            saveNativeAppLanguage(context, it)
                        }
                    })
                    WebSettingsHelp(webCopy("Changes the menus, not Vivian's replies.", "เปลี่ยนภาษาเมนู ไม่กระทบภาษาที่ Vivian ใช้ตอบ",
                        "メニューだけが変わります。Vivian の返信には影響しません。", "메뉴만 바뀌고 Vivian의 답변은 그대로예요.", "只更改菜单语言，不影响 Vivian 的回复。"), palette)
                }
            }
            item("reply-language") {
                Column {
                    WebSettingsRow(reply, palette, control = {
                        WebSettingLanguage(reply, state.language, listOf("global" to mixed) + languages, palette, onReplyLanguage)
                    })
                    WebSettingsHelp(webCopy("Set how Vivian replies. Mixed follows your language mix.", "ล็อกภาษาเดียว หรือเลือก Mixed เพื่อคุยสลับภาษา",
                        "返信言語を設定できます。ミックスは会話に合わせます。", "답변 언어를 정해요. 혼합은 대화에 맞춰요.", "设置回复语言。混合模式跟随你的语言组合。"), palette)
                }
            }
            item("plugins") { WebSettingsRow(plugins, palette, onPlugins) }
            item("storage") {
                Column {
                    WebSettingsRow(storage, palette, onStorage)
                    WebSettingsHelp(webCopy("Check how much cloud space you're using.", "ดูการใช้งานและโควตาพื้นที่คลาวด์",
                        "クラウドの使用容量を確認できます。", "클라우드 사용량을 확인해요.", "查看云存储用量。"), palette)
                }
            }
            item("about") { WebSettingsRow(about, palette, { dialog = WebSettingsDialog.About }) }
            item("update") {
                Column {
                    WebSettingsRow(tr("set.checkUpdates"), palette, onCheckUpdates, enabled = !state.checkingUpdates, tag = "vivian-check-updates", control = {
                        if (state.checkingUpdates) CircularProgressIndicator(Modifier.size(18.dp), color = palette.accent, strokeWidth = 2.dp)
                        else WebIcon(WebGlyph.Refresh, palette.muted, Modifier.size(18.dp))
                    })
                    Text(
                        text = when {
                            state.checkingUpdates -> webCopy("Checking GitHub…", "กำลังตรวจ GitHub…", "GitHub を確認中…", "GitHub 확인 중…", "正在检查 GitHub…")
                            state.lastManualCheckCurrent -> tr("toast.upToDate")
                            else -> trFormat("set.versionLabel", BuildConfig.VERSION_NAME)
                        },
                        modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 7.dp)
                            .testTag("vivian-update-feedback").semantics { liveRegion = LiveRegionMode.Polite },
                        style = webType(14, if (state.lastManualCheckCurrent) palette.accent else palette.muted),
                    )
                }
            }
            if (onAccount != null) item("account") { WebSettingsRow(tr("status.account"), palette, onAccount) }
            item("personality") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WebSettingsHeading(webCopy("Personality & chat style", "ปรับนิสัยและสไตล์การคุย", "性格と話し方", "성격과 대화 스타일", "个性与聊天风格"), palette)
                    OutlinedTextField(instructions, { if (it.length <= 2000) instructions = it }, Modifier.fillMaxWidth(),
                        label = { Text(tr("set.instructions")) }, minLines = 3,
                        textStyle = webType(15, palette.fg), shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent, unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.surface, unfocusedContainerColor = palette.surface,
                            focusedLabelColor = palette.accent, unfocusedLabelColor = palette.muted))
                    Text("${instructions.length} / 2000", Modifier.align(Alignment.End), style = webType(12, palette.muted))
                    WebSettingsRow(tr("save"), palette, { onSaveInstructions(instructions) },
                        enabled = !state.savingInstructions && instructions.trim() != state.customInstructions.trim())
                }
            }
            item("reset") { WebSettingsRow(tr("set.resetBtn"), palette, { dialog = WebSettingsDialog.Reset }, enabled = !state.resetting) }
            item("sign-out") {
                Column {
                    WebSettingsHeading(tr("status.account"), palette)
                    WebSettingsRow(tr("set.signOut"), palette, { dialog = WebSettingsDialog.SignOut })
                    if (state.email.isNotBlank()) WebSettingsHelp(state.email, palette)
                }
            }
        }
    }

    fun close() { dialog = null }
    when (dialog) {
        WebSettingsDialog.About -> AlertDialog(onDismissRequest = ::close, containerColor = palette.surface,
            title = { Text(about, style = webType(21, palette.fg, FontWeight.SemiBold)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Vivian AI Companion", style = webType(17, palette.fg))
                Text(trFormat("set.versionLabel", BuildConfig.VERSION_NAME), style = webType(14, palette.muted))
            } },
            confirmButton = { TextButton(onClick = ::close) { Text(tr("close"), color = palette.accent) } })
        WebSettingsDialog.Reset, WebSettingsDialog.SignOut -> {
            val reset = dialog == WebSettingsDialog.Reset
            AlertDialog(onDismissRequest = ::close, containerColor = palette.surface,
                title = { Text(tr(if (reset) "set.resetTitle" else "set.signOutTitle"), style = webType(21, palette.fg, FontWeight.SemiBold)) },
                text = { Text(tr(if (reset) "set.resetBody" else "set.signOutBody"), style = webType(15, palette.muted)) },
                confirmButton = {
                    TextButton(onClick = { haptic(H.Medium); close(); if (reset) onReset() else onSignOut() }) {
                        Text(tr(if (reset) "set.resetConfirm" else "set.signOutConfirm"), color = palette.accent)
                    }
                }, dismissButton = { TextButton(onClick = ::close) { Text(tr("cancel"), color = palette.muted) } })
        }
        null -> Unit
    }
}

@Composable
private fun WebSettingsHeading(title: String, palette: WebMobilePalette) {
    Text(title, Modifier.padding(start = 16.dp, top = 6.dp).semantics { heading() },
        style = webType(16, palette.muted, FontWeight.Medium))
}

@Composable
private fun WebSettingsHelp(title: String, palette: WebMobilePalette) {
    Text(title, Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 7.dp),
        style = webType(14, palette.muted))
}

@Composable
private fun WebSettingsRow(
    title: String, palette: WebMobilePalette, action: (() -> Unit)? = null,
    enabled: Boolean = true, tag: String? = null, control: (@Composable () -> Unit)? = null,
) {
    val haptic = rememberH()
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(WebSettingShape).background(palette.surface)
        .border(1.dp, palette.border, WebSettingShape)
        .then(if (tag == null) Modifier else Modifier.testTag(tag))
        .then(if (action == null) Modifier else Modifier.clickable(enabled = enabled, role = Role.Button) { haptic(H.Light); action() })
        .padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, Modifier.weight(1f), style = webType(17, if (enabled) palette.fg else palette.muted, FontWeight.SemiBold))
        if (control != null) control()
        else if (action != null) WebIcon(WebGlyph.Chevron, palette.muted, Modifier.size(17.dp))
    }
}

@Composable
private fun WebSettingLanguage(
    label: String, selectedId: String, options: List<Pair<String, String>>, palette: WebMobilePalette, choose: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val haptic = rememberH()
    val current = options.firstOrNull { it.first == selectedId }?.second ?: options.first().second
    Box {
        Row(Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(15.dp)).background(palette.subtle)
            .border(1.dp, palette.border, RoundedCornerShape(15.dp))
            .clickable(role = Role.DropdownList) { haptic(H.Light); open = true }
            .semantics { contentDescription = "$label: $current" }.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(current, style = webType(15, palette.fg), maxLines = 1)
            WebIcon(WebGlyph.Select, palette.muted, Modifier.size(16.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = palette.surface,
            shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)) {
            options.forEach { (id, name) ->
                val active = id == selectedId
                DropdownMenuItem(text = { Text(name, style = webType(16, if (active) palette.accent else palette.fg)) },
                    modifier = Modifier.semantics { selected = active },
                    leadingIcon = { Box(Modifier.size(18.dp)) { if (active) WebIcon(WebGlyph.Check, palette.accent, Modifier.fillMaxSize()) } },
                    onClick = { open = false; if (!active) { haptic(H.Light); choose(id) } })
            }
        }
    }
}
