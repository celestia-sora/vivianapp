package com.celestiasora.vivian.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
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

// Lucide v1.67.0 (ISC): https://lucide.dev/license — native vector paths, not web views.
internal enum class WebGlyph(vararg val nodes: String) {
    Menu("M4 5h16", "M4 12h16", "M4 19h16"),
    Settings("M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915", "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z"),
    Back("m12 19-7-7 7-7", "M19 12H5"),
    Phone("M13.832 16.568a1 1 0 0 0 1.213-.303l.355-.465A2 2 0 0 1 17 15h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2A18 18 0 0 1 2 4a2 2 0 0 1 2-2h3a2 2 0 0 1 2 2v3a2 2 0 0 1-.8 1.6l-.468.351a1 1 0 0 0-.292 1.233 14 14 0 0 0 6.392 6.384"),
    Search("m21 21-4.34-4.34", "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0Z"),
    Close("M18 6 6 18", "m6 6 12 12"),
    Pin("M12 17v5", "M9 10.76a2 2 0 0 1-1.11 1.79l-1.78.9A2 2 0 0 0 5 15.24V16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-.76a2 2 0 0 0-1.11-1.79l-1.78-.9A2 2 0 0 1 15 10.76V7a1 1 0 0 1 1-1 2 2 0 0 0 0-4H8a2 2 0 0 0 0 4 1 1 0 0 1 1 1z"),
    History("M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8", "M3 3v5h5", "M12 7v5l4 2"),
    Brain("M12 18V5", "M15 13a4.17 4.17 0 0 1 -3-4 4.17 4.17 0 0 1 -3 4", "M17.707 6.294A3 3 0 1 0 12 5a3 3 0 1 0 -5.707 1.294", "M17.996 5.125a4 4 0 0 1 2.526 5.77", "M18 18a4 4 0 0 0 2 -7.465", "M19.967 17.482a4 4 0 1 1 -7.967.517 4 4 0 1 1 -7.967-.517", "M6 18a4 4 0 0 1 -2-7.465", "M6.004 5.125a4 4 0 0 0 -2.526 5.77"),
    Shirt("M20.38 3.46 16 2a4 4 0 0 1-8 0L3.62 3.46a2 2 0 0 0-1.34 2.23l.58 3.47a1 1 0 0 0 .99.84H6v10c0 1.1.9 2 2 2h8a2 2 0 0 0 2-2V10h2.15a1 1 0 0 0 .99-.84l.58-3.47a2 2 0 0 0-1.34-2.23z"),
    Image("M5 3h14q2 0 2 2v14q0 2 -2 2h-14q-2 0 -2 -2v-14q0 -2 2 -2Z", "M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z", "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21"),
    Voice("M11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z", "M16 9a5 5 0 0 1 0 6", "M19.364 18.364a9 9 0 0 0 0-12.728"),
    Cloud("M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"),
    Tune("M10 5H3", "M12 19H3", "M14 3v4", "M16 17v4", "M21 12h-9", "M21 19h-5", "M21 5h-7", "M8 10v4", "M8 12H3"),
    Plugin("M6.3 20.3a2.4 2.4 0 0 0 3.4 0L12 18l-6-6-2.3 2.3a2.4 2.4 0 0 0 0 3.4Z", "m2 22 3-3", "M7.5 13.5 10 11", "M10.5 16.5 13 14", "m18 3-4 4h6l-4 4"),
    Chevron("m9 18 6-6-6-6"),
    Select("m7 15 5 5 5-5", "m7 9 5-5 5 5"),
    Check("M20 6 9 17l-5-5"),
    Refresh("M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8", "M21 3v5h-5", "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16", "M8 16H3v5");
}

@Composable
internal fun WebIcon(glyph: WebGlyph, tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    val paths = remember(glyph) { glyph.nodes.map { PathParser().parsePathString(it).toPath() } }
    Canvas(modifier) {
        scale(size.width / 24, size.height / 24, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            paths.forEach { drawPath(it, tint, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}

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
