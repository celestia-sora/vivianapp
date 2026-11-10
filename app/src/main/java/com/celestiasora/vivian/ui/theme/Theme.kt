package com.celestiasora.vivian.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.celestiasora.vivian.data.ThemeMode

val Lavender = Color(0xFFE0D6FF)
val LavenderSoft = Color(0xFFF2ECFF)
val Plum = Color(0xFF241329)
val PlumDeep = Color(0xFF120A17)
val Orchid = Color(0xFFB98AD6)
val OrchidDeep = Color(0xFF8B5AA8)
val Blush = Color(0xFFE88AA0)
val Mint = Color(0xFF9FE6C7)
val NightSurface = Color(0xFF1C1124)
val NightSurfaceHigh = Color(0xFF281735)

private val DarkScheme = darkColorScheme(
    primary = Lavender,
    onPrimary = Plum,
    primaryContainer = Color(0xFF4B2A5E),
    onPrimaryContainer = LavenderSoft,
    secondary = Orchid,
    onSecondary = Plum,
    secondaryContainer = Color(0xFF3A2148),
    onSecondaryContainer = LavenderSoft,
    tertiary = Blush,
    onTertiary = Plum,
    background = PlumDeep,
    onBackground = Color(0xFFF5EEFF),
    surface = NightSurface,
    onSurface = Color(0xFFF5EEFF),
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = Color(0xFFCDBBDD),
    outline = Color(0xFF6C5478),
    outlineVariant = Color(0xFF3B2847),
    error = Color(0xFFFFB4C4),
    onError = Color(0xFF3A0918),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF6E4690),
    onPrimary = Color.White,
    primaryContainer = Lavender,
    onPrimaryContainer = Plum,
    secondary = Color(0xFF8B5AA8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9DDFB),
    onSecondaryContainer = Plum,
    tertiary = Color(0xFFB3506C),
    onTertiary = Color.White,
    background = Color(0xFFF7F2FF),
    onBackground = Plum,
    surface = Color(0xFFFDF9FF),
    onSurface = Plum,
    surfaceVariant = Color(0xFFEDE4F7),
    onSurfaceVariant = Color(0xFF5E5170),
    outline = Color(0xFF8C7B9C),
    outlineVariant = Color(0xFFD9CDE5),
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val VivianTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
        letterSpacing = 1.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        letterSpacing = 0.5.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = 0.2.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.3.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp,
    ),
)

@Composable
fun VivianTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = VivianTypography,
        content = content,
    )
}
