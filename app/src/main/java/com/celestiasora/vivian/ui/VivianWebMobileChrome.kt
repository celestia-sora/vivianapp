package com.celestiasora.vivian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.ThemeMode
import com.celestiasora.vivian.ui.theme.Itim
import com.celestiasora.vivian.ui.theme.SystemSans

internal data class WebMobilePalette(
    val dark: Boolean, val bg: Color, val surface: Color, val subtle: Color, val highlight: Color,
    val track: Color, val fg: Color, val muted: Color, val accent: Color, val border: Color,
)
@Composable
internal fun webMobilePalette(mode: ThemeMode): WebMobilePalette {
    val dark = mode == ThemeMode.DARK || (mode == ThemeMode.SYSTEM && isSystemInDarkTheme())
    return if (dark) WebMobilePalette(true, Color(0xFF19191B), Color(0xFF262629), Color(0xFF303034),
        Color(0xFF42353F), Color(0xFF49494E), Color(0xFFF7F4F6), Color(0xFFC5BDC4), Color(0xFFF5C4DC), Color(0xFF47474B))
    else WebMobilePalette(false, Color(0xFFFFF6FA), Color(0xFFFFFBFD), Color(0xFFFBEDF4),
        Color(0xFFFBE0ED), Color(0xFFEBD6E2), Color(0xFF301C29), Color(0xFF614A5B), Color(0xFFA33567), Color(0xFFEDDDE6))
}

@Composable
internal fun webCopy(en: String, th: String, ja: String, ko: String, zh: String): String =
    when (LocalUiLang.current) {
        UiLang.EN -> en
        UiLang.TH -> th
        UiLang.JA -> ja
        UiLang.KO -> ko
        UiLang.ZH -> zh
    }

@Composable
internal fun webType(size: Int, tint: Color, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = if (LocalUiLang.current == UiLang.TH) Itim else SystemSans,
        fontSize = size.sp, fontWeight = weight, color = tint, lineHeight = (size * 1.31).sp)

@Composable
internal fun WebRoundControl(glyph: WebGlyph, label: String, palette: WebMobilePalette, action: () -> Unit) {
    val haptic = rememberH()
    Box(Modifier.size(48.dp).shadow(if (palette.dark) 0.dp else 2.dp, CircleShape)
        .clip(CircleShape).background(palette.surface).border(1.dp, palette.border, CircleShape)
        .clickable(role = Role.Button) { haptic(H.Light); action() }
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        WebIcon(glyph, palette.fg)
    }
}

@Composable
internal fun WebMobileHeader(
    title: String,
    palette: WebMobilePalette,
    leading: @Composable () -> Unit,
    trailing: @Composable RowScope.() -> Unit,
    quiet: Boolean = false,
) {
    Box(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)) {
        Box(Modifier.align(Alignment.CenterStart)) { leading() }
        Text(title, Modifier.align(Alignment.Center).padding(horizontal = 96.dp),
            style = webType(if (quiet) 15 else 22, if (quiet) palette.muted else palette.fg,
                if (quiet) FontWeight.Normal else FontWeight.Bold), maxLines = 1)
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(4.dp), content = trailing)
    }
}
