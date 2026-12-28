package com.denberg28.weld.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// UI — Theme colors
// Edit these hex values to restyle the app's industrial shop palette.
// Verify text contrast (>= 4.5:1) against BgSteel and CardSteel after any color change.
object WeldColors {
    val BgSteel = Color(0xFF0D1117)
    val CardSteel = Color(0xFF161C24)
    val ElevatedSteel = Color(0xFF202936)
    val BorderSteel = Color(0xFF2F3B4C)

    val ArcOrange = Color(0xFFFF8A1F)
    val MoltenAmber = Color(0xFFFFB703)
    val CoinGold = Color(0xFFFACC15)
    val SafeEmerald = Color(0xFF34D399)
    val InfoCobalt = Color(0xFF38BDF8)
    val DefectCrimson = Color(0xFFF87171)

    val TextPrimary = Color(0xFFF3F6FA)
    val TextSecondary = Color(0xFFA7B4C5)
    val TextMuted = Color(0xFF6F7E92)
}

// UI — Spacing (padding inside containers; gap between sibling elements)
// Edit these dp constants to tighten or loosen layout rhythm globally.
object WeldSpacing {
    val ScreenPadding = 16.dp
    val CardPadding = 14.dp
    val SectionGap = 14.dp
    val ItemGap = 8.dp
    val CardRadius = 14.dp
}

// UI — Typography (size and weight hierarchy)
// Edit font sizes/weights here to adjust readability across phone screen sizes.
private val WeldTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        color = WeldColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        color = WeldColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = WeldColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = WeldColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = WeldColors.TextPrimary
    )
)

private val WeldDarkColorScheme = darkColorScheme(
    primary = WeldColors.ArcOrange,
    onPrimary = Color(0xFF140B02),
    secondary = WeldColors.InfoCobalt,
    onSecondary = Color(0xFF04141F),
    tertiary = WeldColors.SafeEmerald,
    background = WeldColors.BgSteel,
    onBackground = WeldColors.TextPrimary,
    surface = WeldColors.CardSteel,
    onSurface = WeldColors.TextPrimary,
    surfaceVariant = WeldColors.ElevatedSteel,
    onSurfaceVariant = WeldColors.TextSecondary,
    error = WeldColors.DefectCrimson,
    outline = WeldColors.BorderSteel
)

@Composable
fun WeldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WeldDarkColorScheme,
        typography = WeldTypography,
        content = content
    )
}
