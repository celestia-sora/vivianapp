package com.celestiasora.vivian.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.R
import com.celestiasora.vivian.data.ThemeMode

// light-only palette synced with web app/globals.css
val WebBg = Color(0xFFE0D6FF)
val WebBgSoft = Color(0xFFF4EFFF)
val WebBgMid = Color(0xFFCBBBF5)
val WebBgDeep = Color(0xFFB7A3F0)
val WebBgGlow = Color(0xFFFAF6FF)
val Ink = Color(0xFF241329)
val InkSoft = Color(0xFF5F5470)
val InkMuted = Color(0xFF7C6AA8)
val InkFaint = Color(0xFF8D7FA0)
val Accent = Color(0xFFB98AD6)
val AccentSoft = Color(0xFFC4B5FD)
val AccentDeep = Color(0xFF8A6FB5)
val BorderInk = Color(0x29241329)
val BorderInkSoft = Color(0x1F241329)
val Rose = Color(0xFF7C2E4A)
val DangerInk = Color(0xFFB23A5B)
val Blush = Color(0xFFE88AA0)
val Mint = Color(0xFF9FE6C7)
val PanelPaper = Color(0xFFF9F7FA)
val PanelCard = Color(0xFFFFFFFF)
val CardTint = Color(0xFF88627B)
val NightSurface = PanelPaper
val NightSurfaceHigh = Color(0xFFEFE7EC)

// legacy aliases
val Lavender = WebBg
val LavenderSoft = WebBgSoft
val Plum = Ink
val PlumDeep = Color(0xFF2A1B31)
val Orchid = Accent
val OrchidDeep = AccentDeep

private val VivScheme = lightColorScheme(
    primary = AccentDeep,
    onPrimary = Color.White,
    primaryContainer = WebBg,
    onPrimaryContainer = Ink,
    secondary = Accent,
    onSecondary = Ink,
    secondaryContainer = Color(0xFFE9DDFB),
    onSecondaryContainer = Ink,
    tertiary = CardTint,
    onTertiary = Color.White,
    background = WebBg,
    onBackground = Ink,
    surface = PanelPaper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFE7EC),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFF9C8CA8),
    outlineVariant = Color(0xFFDED1DC),
    error = DangerInk,
    onError = Color.White,
    scrim = Color(0xFF090511),
)

val Itim = FontFamily(Font(R.font.itim_regular, FontWeight.Normal))
val ItimFont = Itim

val SystemSans = FontFamily.SansSerif

private val VivianTypography = Typography(
    displayLarge = TextStyle(fontFamily = Itim, fontSize = 44.sp, lineHeight = 52.sp),
    displayMedium = TextStyle(fontFamily = Itim, fontSize = 36.sp, lineHeight = 46.sp),
    displaySmall = TextStyle(fontFamily = Itim, fontSize = 30.sp, lineHeight = 38.sp),
    headlineLarge = TextStyle(fontFamily = Itim, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Itim, fontSize = 29.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Itim, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Itim, fontSize = 22.sp, lineHeight = 29.sp),
    titleMedium = TextStyle(fontFamily = Itim, fontSize = 18.sp, lineHeight = 25.sp),
    titleSmall = TextStyle(fontFamily = Itim, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Itim, fontSize = 17.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Itim, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Itim, fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = Itim, fontSize = 16.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = Itim, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Itim, fontSize = 11.sp, lineHeight = 15.sp),
)

@Composable
fun VivianTheme(@Suppress("UNUSED_PARAMETER") mode: ThemeMode, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VivScheme,
        typography = VivianTypography,
        content = content,
    )
}
