package com.powerplayx.powertv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val PowerBg = Color(0xFF050B13)
val PowerBgSoft = Color(0xFF07131F)
val PowerSurface = Color(0xFF0C1927)
val PowerSurfaceRaised = Color(0xFF112436)
val PowerBorder = Color(0xFF21384D)
val PowerBorderSoft = Color(0xFF162A3B)
val PowerText = Color(0xFFF0F6FC)
val PowerMuted = Color(0xFF9CB2C8)
val PowerDim = Color(0xFF6C849A)
val PowerAccent = Color(0xFF4CE0D2)
val PowerAccentBlue = Color(0xFF6CBDFF)
val PowerDanger = Color(0xFFFF7C86)
val PowerGold = Color(0xFFFFCF66)
val PowerOnAccent = Color(0xFF03212A)

private val PowerColorScheme = darkColorScheme(
    primary = PowerAccent,
    onPrimary = PowerOnAccent,
    primaryContainer = Color(0xFF164852),
    onPrimaryContainer = Color(0xFFB7FBF3),
    secondary = PowerAccentBlue,
    onSecondary = Color(0xFF031E33),
    secondaryContainer = Color(0xFF173449),
    onSecondaryContainer = Color(0xFFD0EAFF),
    tertiary = PowerGold,
    onTertiary = Color(0xFF3B2800),
    background = PowerBg,
    onBackground = PowerText,
    surface = PowerSurface,
    onSurface = PowerText,
    surfaceVariant = PowerSurfaceRaised,
    onSurfaceVariant = PowerMuted,
    outline = PowerBorder,
    outlineVariant = PowerBorderSoft,
    error = PowerDanger,
    onError = Color(0xFF34050A),
    errorContainer = Color(0xFF48151C),
    onErrorContainer = Color(0xFFFFD9DC),
)

private val PowerTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.5.sp,
    ),
)

@Composable
fun PowerTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PowerColorScheme,
        typography = PowerTypography,
        content = content,
    )
}
