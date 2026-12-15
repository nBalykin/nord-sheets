package com.nordsheets.stage4.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object NordColors {
    val Bg = Color(0xFF0F1012)
    val BgElev = Color(0xFF16171A)
    val Card = Color(0xFF1E2024)
    val CardHover = Color(0xFF282B30)
    val SurfaceHighest = Color(0xFF33373E)
    val Oled = Color(0xFF090A0C)

    val Border = Color(0x14FFFFFF)
    val BorderStrong = Color(0x29FFFFFF)

    val TextPrimary = Color(0xFFF2F3F5)
    val TextMuted = Color(0xFFA0A4AD)
    val TextDim = Color(0xFF717680)

    val NordRed = Color(0xFFDC2632)
    val NordRedBright = Color(0xFFEF3B47)
    val NordRedTonal = Color(0x29DC2632)
    val NordRedOnTonal = Color(0xFFFFB4AB)
    val NordRedGlow = Color(0x42DC2632)

    val GreenLed = Color(0xFF34D399)
    val GreenBg = Color(0x2434D399)
    val Amber = Color(0xFFFBBF24)
    val AmberBg = Color(0x24FBBF24)
    val RedDanger = Color(0xFFEF4444)
    val RedBg = Color(0x26EF4444)
    val Blue = Color(0xFF38BDF8)
    val BlueBg = Color(0x2438BDF8)

    val InputBg = Color(0xFF25282F)
    val InputBgFocused = Color(0xFF2B2F37)
    val InputBorder = Color(0x1CFFFFFF)
    val AmberBorder = Color(0x66FBBF24)
    val AmberSubtleBg = Color(0x1CFBBF24)
}

private val NordDarkScheme = darkColorScheme(
    primary = NordColors.NordRed,
    onPrimary = Color.White,
    primaryContainer = NordColors.NordRedTonal,
    onPrimaryContainer = NordColors.NordRedOnTonal,
    secondary = NordColors.Blue,
    onSecondary = Color(0xFF062030),
    secondaryContainer = NordColors.BlueBg,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = NordColors.GreenLed,
    onTertiary = Color(0xFF05291D),
    background = NordColors.Bg,
    onBackground = NordColors.TextPrimary,
    surface = NordColors.BgElev,
    onSurface = NordColors.TextPrimary,
    surfaceVariant = NordColors.Card,
    onSurfaceVariant = NordColors.TextMuted,
    surfaceContainerLowest = NordColors.Oled,
    surfaceContainerLow = NordColors.BgElev,
    surfaceContainer = NordColors.Card,
    surfaceContainerHigh = NordColors.CardHover,
    surfaceContainerHighest = NordColors.SurfaceHighest,
    outline = NordColors.BorderStrong,
    outlineVariant = NordColors.Border,
    error = NordColors.RedDanger,
    onError = Color.White,
    errorContainer = NordColors.RedBg,
    onErrorContainer = NordColors.NordRedOnTonal
)

val NordTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun NordSheetsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NordDarkScheme,
        typography = NordTypography,
        content = content
    )
}
