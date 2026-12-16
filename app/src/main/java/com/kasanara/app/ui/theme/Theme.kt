package com.kasanara.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Washi = Color(0xFFF0E3CE)
val WashiLight = Color(0xFFF7EFE1)
val WashiTrack = Color(0xFFE6D6BC)
val Sumi = Color(0xFF0D0D15)
val Vermilion = Color(0xFFE85D35)
val Prussian = Color(0xFF003153)
val IndigoInk = Color(0xFF2A4056)
val Ochre = Color(0xFFCC7722)

private val UkiyoColorScheme = lightColorScheme(
    primary = Vermilion,
    onPrimary = Washi,
    secondary = Prussian,
    onSecondary = Washi,
    background = Washi,
    onBackground = Sumi,
    surface = WashiLight,
    onSurface = Sumi,
    outline = Sumi
)

val UkiyoTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        color = Sumi
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        color = Sumi
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        color = Sumi
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        color = IndigoInk
    )
)

@Composable
fun KasanaraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UkiyoColorScheme,
        typography = UkiyoTypography,
        content = content
    )
}
