package com.alarmedd.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Playful-but-clean warm palette: charcoal ink, warm paper, vermilion accent, amber highlight
val InkBackground = Color(0xFF121110)
val SurfaceCard = Color(0xFF1C1A18)
val SurfaceElevated = Color(0xFF262320)
val WarmPaper = Color(0xFFF5EFE6)
val MutedStone = Color(0xFFA79E92)
val Vermilion = Color(0xFFFF5A36)
val AmberGlow = Color(0xFFFFB84D)
val MintOk = Color(0xFF39C68C)
val Hairline = Color(0xFF312D29)

private val AlarmeddDarkColors = darkColorScheme(
    primary = Vermilion,
    onPrimary = Color(0xFF121110),
    secondary = AmberGlow,
    onSecondary = Color(0xFF121110),
    background = InkBackground,
    onBackground = WarmPaper,
    surface = SurfaceCard,
    onSurface = WarmPaper,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = MutedStone,
    outline = Hairline
)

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
fun AlarmeddTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlarmeddDarkColors,
        typography = AlarmeddTypography,
        content = content
    )
}
