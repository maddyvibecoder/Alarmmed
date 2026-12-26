package com.alarmedd.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class AlarmeddPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val accent: Color,
    val secondary: Color,
    val ok: Color,
    val hairline: Color,
    val onAccent: Color
)

private val DarkPalette = AlarmeddPalette(
    background = Color(0xFF121110),
    surface = Color(0xFF1C1A18),
    surfaceElevated = Color(0xFF262320),
    textPrimary = Color(0xFFF5EFE6),
    textMuted = Color(0xFFA79E92),
    accent = Color(0xFFFF5A36),
    secondary = Color(0xFFFFB84D),
    ok = Color(0xFF39C68C),
    hairline = Color(0xFF312D29),
    onAccent = Color(0xFF121110)
)

private val LightPalette = AlarmeddPalette(
    background = Color(0xFFF7F2EA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEDE5D8),
    textPrimary = Color(0xFF1A1715),
    textMuted = Color(0xFF6E655B),
    accent = Color(0xFFE84828),
    secondary = Color(0xFFC97B0E),
    ok = Color(0xFF1B9E6B),
    hairline = Color(0xFFDED5C7),
    onAccent = Color(0xFFFFFFFF)
)

val LocalAlarmeddPalette = staticCompositionLocalOf { DarkPalette }

val InkBackground: Color @Composable get() = LocalAlarmeddPalette.current.background
val SurfaceCard: Color @Composable get() = LocalAlarmeddPalette.current.surface
val SurfaceElevated: Color @Composable get() = LocalAlarmeddPalette.current.surfaceElevated
val WarmPaper: Color @Composable get() = LocalAlarmeddPalette.current.textPrimary
val MutedStone: Color @Composable get() = LocalAlarmeddPalette.current.textMuted
val Vermilion: Color @Composable get() = LocalAlarmeddPalette.current.accent
val AmberGlow: Color @Composable get() = LocalAlarmeddPalette.current.secondary
val MintOk: Color @Composable get() = LocalAlarmeddPalette.current.ok
val Hairline: Color @Composable get() = LocalAlarmeddPalette.current.hairline
val OnAccent: Color @Composable get() = LocalAlarmeddPalette.current.onAccent

private val AlarmeddTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 64.sp,
        letterSpacing = (-2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 1.sp
    )
)

@Composable
fun AlarmeddTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.secondary,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textMuted,
            outline = palette.hairline
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.secondary,
            onSecondary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textMuted,
            outline = palette.hairline
        )
    }

    CompositionLocalProvider(LocalAlarmeddPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AlarmeddTypography,
            content = content
        )
    }
}
