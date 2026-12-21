package com.celestiasora.vivian.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.celestiasora.vivian.data.NativePluginApi
import com.celestiasora.vivian.data.PluginRange
import com.celestiasora.vivian.data.PluginRead
import com.celestiasora.vivian.data.PluginStatus
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.data.VivianPlugin
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.ZoneId

@Composable
private fun p(en: String, th: String, ja: String, ko: String, zh: String): String = when (LocalUiLang.current) {
    UiLang.EN -> en
    UiLang.TH -> th
    UiLang.JA -> ja
    UiLang.KO -> ko
    UiLang.ZH -> zh
}

private data class PluginRequest(val tool: VivianPlugin, val range: PluginRange, val id: Int)

@Composable
fun NativePluginsScreen(token: String?, themeMode: ThemeMode, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = webMobilePalette(themeMode)
    // Tear down local results and cancel the network call when the authenticated user changes.
    key(token) { PluginContent(token, colors, onBack, modifier) }
}

@Composable
private fun PluginContent(token: String?, colors: WebMobilePalette, onBack: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    var status by remember { mutableStateOf<Map<VivianPlugin, PluginStatus>>(emptyMap()) }
    var statusTick by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<VivianPlugin?>(null) }
    var range by remember { mutableStateOf(PluginRange.NEXT30) }
    var readCounter by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf<PluginRequest?>(null) }
    var result by remember { mutableStateOf<PluginRead?>(null) }
    var browserError by remember { mutableStateOf(false) }
    val overviewScroll = rememberScrollState()
    val detailScroll = rememberScrollState()
    LaunchedEffect(selected) { if (selected != null) detailScroll.scrollTo(0) }
    LaunchedEffect(statusTick) {
        checking = true
        status = coroutineScope { VivianPlugin.entries.map { plugin ->
            async { plugin to NativePluginApi.status(token, plugin) }
        }.awaitAll().toMap() }
        checking = false
    }
    LaunchedEffect(query) {
        val next = query ?: return@LaunchedEffect
        result = null
        result = NativePluginApi.read(token, next.tool, next.range, zone)
    }

    fun browser(tool: VivianPlugin, permission: String? = null) {
        val uri = (NativePluginApi.ORIGIN + tool.webPath +
            if (permission == "schedule" && tool == VivianPlugin.TASKS) "/schedule"
            else if (permission == "calendar-write" && tool == VivianPlugin.CALENDAR) "#calendar-write"
            else if (permission == "gmail-write" && tool == VivianPlugin.GMAIL) "#gmail-write"
            else if (permission == "gmail-send" && tool == VivianPlugin.GMAIL) "#gmail-send"
            else "").toUri()
        browserError = false
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (_: ActivityNotFoundException) {
            browserError = true
        } catch (_: SecurityException) {
            browserError = true
        }
    }

    fun backFromDetail() {
        selected = null
        query = null
        result = null
        browserError = false
    }
    BackHandler(enabled = selected != null) { backFromDetail() }

    Box(modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 660.dp).fillMaxWidth().fillMaxHeight().statusBarsPadding().navigationBarsPadding()) {
            WebMobileHeader(
                selected?.label ?: p("Plugins", "ปลั๊กอิน", "プラグイン", "플러그인", "插件"), colors,
                leading = {
                    VivianDestinationRound(WebGlyph.Back, tr("back"), colors) {
                        if (selected == null) onBack() else backFromDetail()
                    }
                },
                trailing = {},
            )
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(if (selected == null) overviewScroll else detailScroll)
                    .padding(start = 20.dp, top = 7.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (browserError) {
                    Text(p("No browser could open this page.", "เปิดหน้านี้ในเบราว์เซอร์ไม่ได้", "ブラウザーで開けません", "브라우저에서 열 수 없어요", "无法在浏览器中打开"), style = webType(14, colors.accent))
                }
                val tool = selected
                if (tool == null) {
                    Text(p("Connect apps to Vivian and choose what she can access.", "เชื่อมแอปกับ Vivian และเลือกข้อมูลที่อนุญาต", "Vivian にアプリを接続し、アクセスを管理。", "Vivian에 앱을 연결하고 접근 권한을 관리하세요.", "将应用连接到 Vivian 并管理访问权限。"),
                        style = webType(15, colors.muted))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MCP", Modifier.weight(1f), style = webType(16, colors.fg, FontWeight.SemiBold))
                        VivianDestinationAction(colors, { statusTick++ }, enabled = !checking) {
                            Text(if (checking) p("Checking…", "กำลังตรวจสอบ…", "確認中…", "확인 중…", "正在检查…")
                                else p("Refresh status", "รีเฟรชสถานะ", "状態を更新", "상태 새로고침", "刷新状态"), style = webType(14, if (checking) colors.muted else colors.accent))
                        }
                    }
                    VivianPlugin.entries.forEach { candidate ->
                        PluginCard(candidate, status[candidate], colors) { selected = candidate; range = PluginRange.NEXT30 }
                    }
                } else {
                    Text(toolDescription(tool), style = webType(15, colors.muted))
                    Text(statusLabel(status[tool]), style = webType(14, colors.accent, FontWeight.SemiBold))
                    if (tool == VivianPlugin.CALENDAR && status[tool] == PluginStatus.CONNECTED) {
                        CalendarPicker(range, colors) { range = it; result = null; query = null }
                    }
                    if (status[tool] == PluginStatus.CONNECTED) {
                        VivianDestinationAction(colors, { query = PluginRequest(tool, range, ++readCounter) },
                            enabled = query == null || result != null, background = colors.highlight) {
                            Text(if (query != null && result == null) p("Reading…", "กำลังอ่าน…", "読み込み中…", "읽는 중…", "正在读取…")
                                else p("Read now", "อ่านตอนนี้", "今すぐ読む", "지금 읽기", "立即读取"), style = webType(15, colors.accent, FontWeight.SemiBold))
                        }
                    }
                    when (val read = result) {
                        is PluginRead.Error -> Text(statusLabel(read.status), style = webType(14, colors.accent))
                        is PluginRead.Results -> PluginResults(read, colors)
                        null -> Unit
                    }
                    HorizontalDivider(color = colors.border)
                    Text(p("Manage in browser", "จัดการในเบราว์เซอร์", "ブラウザーで管理", "브라우저에서 관리", "在浏览器中管理"),
                        style = webType(16, colors.fg, FontWeight.SemiBold))
                    BrowserLink(colors, p("Connect or manage access", "เชื่อมหรือจัดการสิทธิ์", "接続または権限管理", "연결 또는 권한 관리", "连接或管理权限")) { browser(tool) }
                    when (tool) {
                        VivianPlugin.TASKS -> BrowserLink(colors, p("Schedule reminders", "ตั้งเวลาการเตือน", "リマインダーを設定", "알림 예약", "设置提醒")) { browser(tool, "schedule") }
                        VivianPlugin.CALENDAR -> BrowserLink(colors, p("Create or edit private events", "สร้างหรือแก้ไขนัดส่วนตัว", "非公開の予定を作成・編集", "비공개 일정 만들기·편집", "创建或编辑私人活动")) { browser(tool, "calendar-write") }
                        VivianPlugin.GMAIL -> {
                            BrowserLink(colors, p("Save email drafts", "บันทึกอีเมลฉบับร่าง", "メールの下書き保存", "이메일 초안 저장", "保存邮件草稿")) { browser(tool, "gmail-write") }
                            BrowserLink(colors, p("Send email after approval", "ส่งอีเมลหลังอนุมัติ", "承認後にメール送信", "승인 후 이메일 보내기", "获准后发送邮件")) { browser(tool, "gmail-send") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserLink(colors: WebMobilePalette, title: String, onClick: () -> Unit) {
    VivianDestinationAction(colors, onClick, Modifier.fillMaxWidth()) {
        Text(title, Modifier.weight(1f), style = webType(15, colors.fg))
        WebIcon(WebGlyph.Chevron, colors.muted, Modifier.size(16.dp))
    }
}

@Composable
private fun PluginCard(plugin: VivianPlugin, status: PluginStatus?, colors: WebMobilePalette, onClick: () -> Unit) {
    val icon = when (plugin) {
        VivianPlugin.TASKS -> Icons.Outlined.TaskAlt
        VivianPlugin.CALENDAR -> Icons.Outlined.CalendarToday
        VivianPlugin.GMAIL -> Icons.Outlined.Email
    }
    VivianDestinationAction(colors, onClick, Modifier.fillMaxWidth(),
        padding = PaddingValues(horizontal = 13.dp, vertical = 12.dp)) {
        Box(Modifier.size(39.dp).background(colors.subtle, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(plugin.label, style = webType(16, colors.fg, FontWeight.SemiBold))
            Text(toolDescription(plugin), style = webType(13, colors.muted))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (status == PluginStatus.CONNECTED) Box(Modifier.size(7.dp)
                    .background(if (colors.dark) Color(0xFF91DDBB) else Color(0xFF267151), CircleShape))
                Text(statusLabel(status), style = webType(12, colors.muted))
            }
        }
        WebIcon(WebGlyph.Chevron, colors.muted, Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarPicker(range: PluginRange, colors: WebMobilePalette, onChange: (PluginRange) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PluginRange.entries.forEach { option ->
            VivianDestinationAction(colors, { onChange(option) }, selected = option == range,
                background = if (option == range) colors.highlight else colors.surface,
                padding = PaddingValues(horizontal = 11.dp, vertical = 5.dp)) {
                Text(when (option) {
                    PluginRange.TODAY -> p("Today", "วันนี้", "今日", "오늘", "今天")
                    PluginRange.NEXT7 -> p("Next 7 days", "7 วันข้างหน้า", "今後7日間", "다음 7일", "未来7天")
                    PluginRange.NEXT30 -> p("Next 30 days", "30 วันข้างหน้า", "今後30日間", "다음 30일", "未来30天")
                    PluginRange.NEXT90 -> p("Next 90 days", "90 วันข้างหน้า", "今後90日間", "다음 90일", "未来90天")
                    PluginRange.PAST30 -> p("Previous 30 days", "30 วันที่ผ่านมา", "過去30日間", "지난 30일", "过去30天")
                }, style = webType(14, if (option == range) colors.accent else colors.fg))
            }
        }
    }
}

@Composable
private fun PluginResults(results: PluginRead.Results, colors: WebMobilePalette) {
    results.window?.let { window ->
        val dates = if (window.firstDay == window.lastDay) window.firstDay.toString() else "${window.firstDay} – ${window.lastDay}"
        Text(dates + " · " + window.zone.id, style = webType(13, colors.muted))
    }
    if (results.rows.isEmpty()) Text(p("Nothing found for this selection.", "ไม่พบรายการตามช่วงที่เลือก", "選択した条件に項目がありません", "선택한 조건에 맞는 항목이 없어요", "未找到符合条件的条目"), color = colors.muted)
    results.rows.forEach { row ->
        Column(Modifier.fillMaxWidth().background(colors.surface, RoundedCornerShape(15.dp)).border(1.dp, colors.border, RoundedCornerShape(15.dp)).padding(12.dp)) {
            Text(row.title.ifBlank { p("(Untitled)", "(ไม่มีชื่อ)", "（無題）", "(제목 없음)", "（无标题）") }, color = colors.fg)
            row.dates?.let { Text(it, style = webType(13, colors.muted)) }
        }
    }
    if (results.more) Text(p("More items are available in Google.", "ยังมีรายการเพิ่มเติมใน Google", "Google に続きがあります", "Google에 더 많은 항목이 있어요", "Google 中还有更多条目"), style = webType(13, colors.muted))
}

@Composable
private fun toolDescription(plugin: VivianPlugin) = when (plugin) {
    VivianPlugin.TASKS -> p("Read open tasks in your default list.", "อ่านงานค้างในรายการหลัก", "既定のリストの未完了タスクを読む。", "기본 목록의 미완료 작업을 읽어요.", "读取默认列表中的待办任务。")
    VivianPlugin.CALENDAR -> p("Read events on your primary calendar.", "อ่านนัดในปฏิทินหลัก", "メインカレンダーの予定を読む。", "기본 캘린더의 일정을 읽어요.", "读取主日历中的活动。")
    VivianPlugin.GMAIL -> p("Read recent inbox subjects only.", "อ่านเฉพาะหัวข้ออีเมลล่าสุด", "最近の受信メールの件名のみ。", "최근 받은 메일 제목만 읽어요.", "仅查看最近的收件箱主题。")
}

@Composable
private fun statusLabel(status: PluginStatus?) = when (status) {
    PluginStatus.CONNECTED -> p("Connected · Read only", "เชื่อมแล้ว · อ่านเท่านั้น", "接続済み · 読み取り専用", "연결됨 · 읽기 전용", "已连接 · 只读")
    PluginStatus.DISCONNECTED -> p("Connect in browser", "เชื่อมในเบราว์เซอร์", "ブラウザーで接続", "브라우저에서 연결", "在浏览器中连接")
    PluginStatus.UNAVAILABLE -> p("Unavailable for this account", "บัญชีนี้ยังใช้ไม่ได้", "このアカウントでは利用できません", "이 계정에서는 사용할 수 없어요", "此账号不可用")
    PluginStatus.SIGN_IN -> p("Sign in to check access", "ลงชื่อเข้าใช้เพื่อตรวจสิทธิ์", "ログインして権限を確認", "로그인하여 권한 확인", "登录后检查权限")
    PluginStatus.RETRY -> p("Couldn't check · Try again", "ตรวจไม่ได้ · ลองอีกครั้ง", "確認できません · 再試行", "확인 실패 · 다시 시도", "检查失败 · 请重试")
    null -> p("Checking…", "กำลังตรวจสอบ…", "確認中…", "확인 중…", "正在检查…")
}
