package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.celestiasora.vivian.BuildConfig
import com.celestiasora.vivian.data.Screen
import com.celestiasora.vivian.data.ThemeMode

private val SettingCardShape = RoundedCornerShape(22.dp)
private enum class SettingSheet { About, Reset, SignOut }
private enum class SettingLanguage { App, Reply }
private enum class SettingSection { Appearance, General, About, Personality, Account }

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
    onNavigatePanel: ((Screen) -> Unit)? = null,
) {
    val palette = webMobilePalette(state.themeMode)
    val context = LocalContext.current
    val appLocale = rememberNativeAppLanguageSetting()
    val languages = supportedNativeLanguages.map { it to uiLangFor(it).nativeName }
    val app = webCopy("App language", "ภาษาแอป", "アプリの言語", "앱 언어", "应用语言")
    val reply = webCopy("Reply language", "ภาษาที่ Vivian ตอบ", "返信の言語", "응답 언어", "回复语言")
    val appOptions = listOf("system" to webCopy(
        "Device default", "ตามภาษาเครื่อง", "端末の設定", "기기 기본값", "跟随设备",
    )) + languages
    val replyOptions = listOf("global" to webCopy("Mixed", "ภาษาผสม", "ミックス", "혼합", "混合")) + languages
    val about = webCopy("About Vivian", "เกี่ยวกับ Vivian", "Vivian について", "Vivian 정보", "关于 Vivian")
    val dark = webCopy("Dark mode", "โหมดมืด", "ダークモード", "다크 모드", "深色模式")
    val storage = webCopy("Storage", "พื้นที่จัดเก็บ", "ストレージ", "저장 공간", "存储空间")
    val menuLabel = webCopy("Open menu", "เปิดเมนู", "メニューを開く", "메뉴 열기", "打开菜单")
    val callLabel = webCopy("Call Vivian", "โทรหา Vivian", "Vivian に電話", "Vivian에게 전화", "呼叫 Vivian")
    val headingText = tr("title.settings")
    val backHaptics = LocalHapticFeedback.current
    val keyboardUp = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val listState = rememberLazyListState()
    var sheet by rememberSaveable { mutableStateOf<SettingSheet?>(null) }
    var draft by rememberSaveable { mutableStateOf(state.customInstructions) }
    var openLanguage by remember { mutableStateOf<SettingLanguage?>(null) }
    var pickerRetained by remember { mutableStateOf(false) }
    var solidMenus by remember(context) { mutableStateOf(prefersSolidMenus(context)) }
    val languageBackdrop = rememberMenuBackdrop(pickerRetained && !solidMenus)
    // Keep the last menu's identity while its surface travels back to its trigger.
    var menuLanguage by remember { mutableStateOf(SettingLanguage.App) }
    var appAnchor by remember { mutableStateOf<Rect?>(null) }
    var replyAnchor by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(state.customInstructions) { draft = state.customInstructions }
    LaunchedEffect(openPersonality) {
        if (openPersonality) listState.scrollToItem(SettingSection.Personality.ordinal)
    }

    fun openPicker(language: SettingLanguage) {
        menuLanguage = language
        pickerRetained = true
        openLanguage = language
    }
    val headerLeading: @Composable () -> Unit = {
        SettingsRound(WebGlyph.Back, tr("back"), palette, onBack)
    }
    val headerTrailing: @Composable RowScope.() -> Unit = {
        SettingsRound(WebGlyph.Menu, menuLabel, palette, onOpenDrawer)
        onCall?.let { SettingsRound(WebGlyph.Phone, callLabel, palette, it) }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(palette.bg).statusBarsPadding().imePadding()) {
        // The shell already owns the left app rail on a tablet and bottom tabs on a phone.
        // This second column is Settings-only navigation, just like the wide web panel.
        val expanded = maxWidth >= 690.dp && onNavigatePanel != null
        Row(
            Modifier.align(Alignment.TopCenter).widthIn(max = 980.dp).fillMaxWidth().fillMaxHeight().menuBackdropSource(languageBackdrop)
                .testTag(if (expanded) "vivian-settings-wide" else "vivian-settings-phone"),
        ) {
            if (expanded) {
                SettingsPanelRail(palette, requireNotNull(onNavigatePanel))
                VerticalDivider(color = palette.border)
            }
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.widthIn(max = 690.dp).fillMaxWidth()) {
                    if (expanded) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 22.dp, end = 20.dp, top = 13.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            headerLeading()
                            Column(Modifier.weight(1f)) {
                                Text("Vivian", style = webType(12, palette.accent, FontWeight.SemiBold))
                                Text(headingText, Modifier.semantics { heading() }, style = webType(24, palette.fg, FontWeight.Bold))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), content = headerTrailing)
                        }
                    } else {
                        WebMobileHeader(headingText, palette, headerLeading, headerTrailing)
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = 690.dp).fillMaxWidth().weight(1f)
                        .chatDrawerSwipe(enabled = openLanguage == null && sheet == null && !keyboardUp, allowChildPress = true) {
                            backHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBack()
                        }.testTag("vivian-settings-list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item(SettingSection.Appearance.name) {
                        SettingsSection(webCopy("Appearance", "รูปลักษณ์", "表示", "화면 표시", "外观"), palette) {
                            SettingsAppearanceSwitch(dark, palette, expanded, palette.dark) {
                                onThemeChange(if (it) ThemeMode.DARK else ThemeMode.LIGHT)
                            }
                            SettingsCaption(webCopy(
                                "Use a dark background in the app.", "ใช้พื้นหลังสีเข้มในแอป", "アプリの背景を暗くします。",
                                "앱 배경을 어둡게 표시합니다.", "让应用使用深色背景。",
                            ), palette)
                            SettingsAppearanceSwitch(webCopy("Reduce transparency", "ลดความโปร่งใส",
                                "透明度を下げる", "투명도 줄이기", "降低透明度"), palette, expanded, solidMenus) {
                                solidMenus = it
                                setSolidMenus(context, it)
                            }
                        }
                    }
                    item(SettingSection.General.name) {
                        SettingsSection(webCopy("General", "ทั่วไป", "一般", "일반", "通用"), palette) {
                            SettingsRow(app, WebGlyph.Tune, palette, expanded, accessory = {
                                SettingsLanguageControl(app, settingLabel(appOptions, appLocale.value), palette,
                                    onAnchor = { appAnchor = it }, onOpen = { openPicker(SettingLanguage.App) })
                            })
                            SettingsCaption(webCopy(
                                "Changes the menus, not Vivian's replies.", "เปลี่ยนภาษาเมนู ไม่เปลี่ยนภาษาที่ Vivian ใช้ตอบ",
                                "メニューの表示言語だけを変更します。", "메뉴 언어만 바뀌고 Vivian의 답변은 그대로예요.", "只更改菜单语言，不影响 Vivian 的回复。",
                            ), palette)
                            SettingsRow(reply, WebGlyph.Voice, palette, expanded, accessory = {
                                SettingsLanguageControl(reply, settingLabel(replyOptions, state.language), palette,
                                    onAnchor = { replyAnchor = it }, onOpen = { openPicker(SettingLanguage.Reply) })
                            })
                            SettingsCaption(webCopy(
                                "Mixed follows the languages you use.", "โหมดภาษาผสมจะตามภาษาที่คุณใช้",
                                "ミックスでは、使った言語に合わせて返信します。", "혼합은 사용한 언어에 맞춰 답해요。", "混合模式会跟随你使用的语言。",
                            ), palette)
                            SettingsRow(webCopy("Plugins", "ปลั๊กอิน", "プラグイン", "플러그인", "插件"), WebGlyph.Plugin, palette, expanded, onClick = onPlugins)
                            SettingsRow(storage, WebGlyph.Cloud, palette, expanded, onClick = onStorage)
                            SettingsCaption(webCopy(
                                "See how much cloud space you're using.", "ดูพื้นที่บนคลาวด์ที่ใช้ไป",
                                "クラウドの使用容量を確認します。", "클라우드 사용량을 확인하세요.", "查看云端空间用量。",
                            ), palette)
                        }
                    }
                    item(SettingSection.About.name) {
                        SettingsSection(webCopy("About & updates", "เกี่ยวกับและอัปเดต", "情報とアップデート", "정보 및 업데이트", "关于与更新"), palette) {
                            SettingsRow(about, WebGlyph.Settings, palette, expanded, onClick = { sheet = SettingSheet.About })
                            SettingsRow(
                                tr("set.checkUpdates"), WebGlyph.Refresh, palette, expanded, onClick = onCheckUpdates,
                                enabled = !state.checkingUpdates, tag = "vivian-check-updates", accessory = {
                                    if (state.checkingUpdates) {
                                        CircularProgressIndicator(Modifier.size(18.dp), color = palette.accent, strokeWidth = 2.dp)
                                    } else WebIcon(WebGlyph.Refresh, palette.muted, Modifier.size(17.dp))
                                },
                            )
                            SettingsCaption(
                                when {
                                    state.checkingUpdates -> webCopy("Checking GitHub.", "กำลังเช็ก GitHub…", "GitHub を確認中…", "GitHub 확인 중…", "正在检查 GitHub…")
                                    state.lastManualCheckCurrent -> tr("toast.upToDate")
                                    else -> trFormat("set.versionLabel", BuildConfig.VERSION_NAME)
                                }, palette,
                                modifier = Modifier.testTag("vivian-update-feedback").semantics { liveRegion = LiveRegionMode.Polite },
                                emphasized = state.lastManualCheckCurrent,
                            )
                        }
                    }
                    item(SettingSection.Personality.name) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PersonalityHeading(webCopy("Personality & chat style", "ปรับนิสัยและสไตล์การคุย", "性格と話し方", "성격과 대화 스타일", "个性与聊天风格"), palette)
                            VivianSafeInput(draft, { if (it.length <= 2000) draft = it },
                                tr("set.instructions"), palette.fg, palette.muted, palette.border, palette.accent, palette.surface,
                                modifier = Modifier.fillMaxWidth(), fieldModifier = Modifier.testTag("vivian-personality-field"),
                                singleLine = false, minLines = 3, style = webType(15, palette.fg))
                            Text("${draft.length} / 2000", Modifier.align(Alignment.End), style = webType(12, palette.muted))
                            PersonalitySaveRow(tr("save"), palette, { onSaveInstructions(draft) },
                                enabled = !state.savingInstructions && draft.trim() != state.customInstructions.trim())
                        }
                    }
                    item(SettingSection.Account.name) {
                        SettingsSection(tr("status.account"), palette) {
                            if (onAccount != null) SettingsRow(tr("status.account"), WebGlyph.Settings, palette, expanded, onClick = onAccount)
                            if (state.email.isNotBlank()) SettingsCaption(state.email, palette)
                            SettingsRow(tr("set.resetBtn"), WebGlyph.Refresh, palette, expanded, enabled = !state.resetting,
                                dangerous = true, onClick = { sheet = SettingSheet.Reset })
                            SettingsRow(tr("set.signOut"), WebGlyph.Back, palette, expanded, dangerous = true, onClick = { sheet = SettingSheet.SignOut })
                        }
                    }
                }
            }
        }

        val isAppPicker = menuLanguage == SettingLanguage.App
        SettingsLanguageMenu(
            open = openLanguage != null, backdrop = languageBackdrop, onClosed = { pickerRetained = false },
            anchor = if (isAppPicker) appAnchor else replyAnchor,
            title = if (isAppPicker) app else reply,
            active = if (isAppPicker) appLocale.value else state.language,
            options = if (isAppPicker) appOptions else replyOptions,
            palette = palette,
            onDismiss = { openLanguage = null },
            onChoose = {
                openLanguage = null
                if (isAppPicker) {
                    appLocale.value = it
                    saveNativeAppLanguage(context, it)
                } else onReplyLanguage(it)
            },
        )
    }

    SettingsSheet(sheet, about, palette, onClose = { sheet = null }, onReset = onReset, onSignOut = onSignOut)
}

private fun settingLabel(options: List<Pair<String, String>>, value: String) =
    options.firstOrNull { it.first == value }?.second ?: options.first().second

@Composable
private fun SettingsSection(title: String, palette: WebMobilePalette, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.padding(horizontal = 14.dp).semantics { heading() },
            style = webType(15, palette.muted, FontWeight.SemiBold))
        content()
    }
}

@Composable
private fun PersonalityHeading(title: String, palette: WebMobilePalette) {
    Text(title, Modifier.padding(start = 16.dp, top = 6.dp).semantics { heading() },
        style = webType(16, palette.muted, FontWeight.Medium))
}

@Composable
private fun PersonalitySaveRow(title: String, palette: WebMobilePalette, action: () -> Unit, enabled: Boolean) {
    val shape = RoundedCornerShape(24.dp)
    val haptic = rememberH()
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(shape).background(palette.surface)
        .border(1.dp, palette.border, shape)
        .clickable(enabled = enabled, role = Role.Button) { haptic(H.Light); action() }
        .padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, Modifier.weight(1f), style = webType(17, if (enabled) palette.fg else palette.muted, FontWeight.SemiBold))
        WebIcon(WebGlyph.Chevron, palette.muted, Modifier.size(17.dp))
    }
}

@Composable
private fun SettingsCaption(text: String, palette: WebMobilePalette, modifier: Modifier = Modifier, emphasized: Boolean = false) {
    Text(text, modifier.padding(start = 14.dp, end = 14.dp, bottom = 2.dp),
        style = webType(14, if (emphasized) palette.accent else palette.muted))
}

@Composable
private fun SettingsRound(glyph: WebGlyph, name: String, palette: WebMobilePalette, onClick: () -> Unit) {
    VivianGrowthButton(
        action = onClick,
        modifier = Modifier.semantics { contentDescription = name },
    ) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(palette.surface)
            .border(1.dp, palette.border, CircleShape), contentAlignment = Alignment.Center) {
            WebIcon(glyph, palette.fg)
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    glyph: WebGlyph,
    palette: WebMobilePalette,
    showIcon: Boolean,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    dangerous: Boolean = false,
    tag: String? = null,
    accessory: (@Composable () -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val press = if (onClick == null) Modifier else Modifier.clickable(
        interactionSource = source, indication = null, enabled = enabled, role = Role.Button,
    ) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
    val tint = when {
        !enabled -> palette.muted
        dangerous -> if (palette.dark) Color(0xFFFFA6BB) else Color(0xFF922947)
        else -> palette.fg
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 55.dp).then(if (tag == null) Modifier else Modifier.testTag(tag)).then(press),
    ) {
        Row(
            settingsPressLayer(source, onClick != null && enabled)
                .fillMaxWidth().heightIn(min = 55.dp).clip(SettingCardShape).background(palette.surface)
                .border(1.dp, palette.border, SettingCardShape).padding(horizontal = 15.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (showIcon) SettingIconChip(glyph, if (enabled) palette.accent else palette.muted, palette)
            Text(title, Modifier.weight(1f), style = webType(16, tint, FontWeight.SemiBold))
            if (accessory != null) accessory()
            else if (onClick != null) WebIcon(WebGlyph.Chevron, palette.muted, Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingIconChip(glyph: WebGlyph, tint: Color, palette: WebMobilePalette) {
    Box(Modifier.size(29.dp).background(palette.subtle, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
        WebIcon(glyph, tint, Modifier.size(16.dp))
    }
}

@Composable
private fun settingsPressLayer(source: MutableInteractionSource, enabled: Boolean, factor: Float = 1.024f): Modifier {
    val motion = ValueAnimator.areAnimatorsEnabled()
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (motion && enabled && pressed) factor else 1f, spring(dampingRatio = .78f, stiffness = 560f),
        label = "settings-own-control",
    )
    return Modifier.graphicsLayer {
        scaleX = if (motion) scale else 1f
        scaleY = if (motion) scale else 1f
    }
}

@Composable
private fun SettingsAppearanceSwitch(label: String, palette: WebMobilePalette, showIcon: Boolean, checked: Boolean, onChange: (Boolean) -> Unit) {
    val source = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val motion = ValueAnimator.areAnimatorsEnabled()
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = .76f, stiffness = 525f), label = "settings-appearance-switch",
    )
    Box(
        Modifier.fillMaxWidth().heightIn(min = 55.dp).toggleable(
            value = checked, interactionSource = source, indication = null, role = Role.Switch,
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onChange(it)
        },
    ) {
        Row(
            settingsPressLayer(source, enabled = true).fillMaxWidth().heightIn(min = 55.dp)
                .clip(SettingCardShape).background(palette.surface).border(1.dp, palette.border, SettingCardShape)
                .padding(horizontal = 15.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (showIcon) SettingIconChip(WebGlyph.Tune, palette.accent, palette)
            Text(label, Modifier.weight(1f), style = webType(16, palette.fg, FontWeight.SemiBold))
            Box(
                Modifier.size(52.dp, 31.dp).clip(CircleShape)
                    .background(if (checked) palette.accent else palette.track).padding(4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.offset(x = if (motion) thumbOffset else if (checked) 20.dp else 0.dp)
                    .size(23.dp).background(if (checked && palette.dark) palette.bg else palette.surface, CircleShape))
            }
        }
    }
}

@Composable
private fun SettingsLanguageControl(
    label: String,
    current: String,
    palette: WebMobilePalette,
    onAnchor: (Rect) -> Unit,
    onOpen: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.widthIn(max = 142.dp).heightIn(min = 46.dp).onGloballyPositioned {
            onAnchor(Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())))
        }.semantics { contentDescription = "$label: $current" }
            .clickable(interactionSource = source, indication = null, role = Role.DropdownList) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpen()
            },
    ) {
        Row(
            settingsPressLayer(source, enabled = true, factor = 1.045f)
                .heightIn(min = 46.dp).clip(shape).background(palette.subtle).border(1.dp, palette.border, shape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(current, Modifier.weight(1f, fill = false), style = webType(14, palette.fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
            WebIcon(WebGlyph.Select, palette.muted, Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingsLanguageMenu(
    open: Boolean, backdrop: VivianMenuBackdrop?, onClosed: () -> Unit,
    anchor: Rect?,
    title: String,
    active: String,
    options: List<Pair<String, String>>,
    palette: WebMobilePalette,
    onDismiss: () -> Unit,
    onChoose: (String) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    VivianSourceMenu(open, anchor, title, palette.surface, palette.border, width = 218.dp,
        modifier = Modifier.fillMaxSize(), onDismiss = onDismiss, onClosed = onClosed, backdrop = backdrop) { canActivate ->
        Spacer(Modifier.height(6.dp))
        for ((id, name) in options) {
            val selected = id == active
            val shape = RoundedCornerShape(13.dp)
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp).heightIn(min = 45.dp).selectable(
                    selected = selected, interactionSource = source, indication = null, enabled = canActivate, role = Role.RadioButton,
                ) {
                    if (selected) onDismiss() else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChoose(id)
                    }
                },
            ) {
                Row(
                    settingsPressLayer(source, canActivate, 1.015f).fillMaxWidth().heightIn(min = 45.dp)
                        .clip(shape).background(if (selected) palette.highlight else Color.Transparent).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(Modifier.size(17.dp)) {
                        if (selected) WebIcon(WebGlyph.Check, palette.accent, Modifier.fillMaxSize())
                    }
                    Text(name, style = webType(15, if (selected) palette.accent else palette.fg))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun SettingsPanelRail(palette: WebMobilePalette, navigate: (Screen) -> Unit) {
    val title = webCopy("Preferences", "การตั้งค่า", "環境設定", "환경설정", "偏好设置")
    Column(
        Modifier.width(176.dp).fillMaxHeight().background(palette.surface).verticalScroll(rememberScrollState())
            .padding(horizontal = 9.dp, vertical = 13.dp).testTag("vivian-settings-preferences"),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, Modifier.padding(start = 10.dp, bottom = 11.dp).semantics { heading() }, style = webType(16, palette.fg, FontWeight.SemiBold))
        Text(webCopy("Companion", "เพื่อนคู่ใจ", "コンパニオン", "컴패니언", "伙伴"),
            Modifier.padding(start = 10.dp, bottom = 3.dp), style = webType(12, palette.muted))
        SettingsRailRow(tr("title.conversations"), WebGlyph.History, palette) { navigate(Screen.CONVERSATIONS) }
        SettingsRailRow(tr("title.memories"), WebGlyph.Brain, palette) { navigate(Screen.MEMORY) }
        SettingsRailRow(tr("title.character"), WebGlyph.Shirt, palette) { navigate(Screen.CHARACTER) }
        SettingsRailRow(tr("title.scenes"), WebGlyph.Image, palette) { navigate(Screen.SCENES) }
        SettingsRailRow(tr("title.voice"), WebGlyph.Voice, palette) { navigate(Screen.VOICE) }
        Text(webCopy("System", "ระบบ", "システム", "시스템", "系统"),
            Modifier.padding(start = 10.dp, top = 9.dp, bottom = 3.dp), style = webType(12, palette.muted))
        SettingsRailRow(tr("title.status"), WebGlyph.Cloud, palette) { navigate(Screen.STATUS) }
        SettingsRailRow(tr("title.settings"), WebGlyph.Settings, palette, selected = true, action = null)
    }
}

@Composable
private fun SettingsRailRow(title: String, glyph: WebGlyph, palette: WebMobilePalette, selected: Boolean = false, action: (() -> Unit)?) {
    val source = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val clickable = if (action == null) Modifier else Modifier.clickable(
        interactionSource = source, indication = null, role = Role.Button,
    ) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); action() }
    Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).then(clickable).semantics { this.selected = selected }) {
        Row(
            settingsPressLayer(source, action != null).fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                .background(if (selected) palette.highlight else Color.Transparent).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            WebIcon(glyph, if (selected) palette.accent else palette.muted, Modifier.size(16.dp))
            Text(title, style = webType(13, if (selected) palette.accent else palette.fg), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SettingsSheet(
    sheet: SettingSheet?, about: String, palette: WebMobilePalette,
    onClose: () -> Unit, onReset: () -> Unit, onSignOut: () -> Unit,
) {
    if (sheet == null) return
    val isAbout = sheet == SettingSheet.About
    val reset = sheet == SettingSheet.Reset
    val haptics = LocalHapticFeedback.current
    val danger = if (palette.dark) Color(0xFFFFA6BB) else Color(0xFF922947)
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = palette.surface,
        shape = RoundedCornerShape(25.dp),
        title = {
            Text(if (isAbout) about else tr(if (reset) "set.resetTitle" else "set.signOutTitle"),
                style = webType(21, palette.fg, FontWeight.SemiBold))
        },
        text = {
            if (isAbout) Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Vivian AI Companion", style = webType(16, palette.fg))
                Text(trFormat("set.versionLabel", BuildConfig.VERSION_NAME), style = webType(14, palette.muted))
            } else Text(tr(if (reset) "set.resetBody" else "set.signOutBody"), style = webType(15, palette.muted))
        },
        confirmButton = {
            TextButton(onClick = {
                haptics.performHapticFeedback(if (isAbout) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
                onClose()
                if (!isAbout) if (reset) onReset() else onSignOut()
            }) {
                Text(tr(if (isAbout) "close" else if (reset) "set.resetConfirm" else "set.signOutConfirm"),
                    color = if (isAbout) palette.accent else danger)
            }
        },
        dismissButton = if (isAbout) null else ({
            TextButton(onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClose()
            }) {
                Text(tr("cancel"), color = palette.muted)
            }
        }),
    )
}
