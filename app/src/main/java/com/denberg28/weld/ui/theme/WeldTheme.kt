package com.denberg28.weld.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// UI — Theme colors (White & Dark Blue base theme)
// Edit these hex values to restyle the app palette; keep >= 4.5:1 text contrast on white surfaces.
object WeldColors {
    val BgSteel = Color(0xFFF5F8FC)          // Clean off-white screen background
    val CardSteel = Color(0xFFFFFFFF)        // Pure white cards
    val ElevatedSteel = Color(0xFFE7EFFA)    // Soft blue surface tint
    val BorderSteel = Color(0xFFCCD8E8)      // Crisp light-navy border

    val DarkBlue = Color(0xFF0F264C)         // Primary deep dark blue
    val RoyalBlue = Color(0xFF1D4ED8)        // Interactive cobalt accent
    val PlateNavy = Color(0xFF102442)        // Dark navy steel coupon viewport

    // Semantic accents (ArcOrange aliased to DarkBlue so primary buttons & dials stay White/Dark Blue)
    val ArcOrange = DarkBlue
    val MoltenAmber = Color(0xFFD97706)
    val CoinGold = Color(0xFFB45309)
    val SafeEmerald = Color(0xFF0D9468)
    val InfoCobalt = RoyalBlue
    val DefectCrimson = Color(0xFFDC2626)

    val TextPrimary = Color(0xFF0A1D38)      // Deep dark-blue body & heading text
    val TextSecondary = Color(0xFF476082)    // Muted slate-blue secondary text
    val TextMuted = Color(0xFF7086A3)        // Captions & micro labels
}

// UI — Spacing (padding inside containers; gap between sibling elements)
object WeldSpacing {
    val ScreenPadding = 16.dp
    val CardPadding = 14.dp
    val SectionGap = 12.dp
    val ItemGap = 8.dp
    val CardRadius = 14.dp
}

// UI — Typography (size and weight hierarchy)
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

private val WeldLightColorScheme = lightColorScheme(
    primary = WeldColors.DarkBlue,
    onPrimary = Color.White,
    secondary = WeldColors.RoyalBlue,
    onSecondary = Color.White,
    tertiary = WeldColors.SafeEmerald,
    onTertiary = Color.White,
    background = WeldColors.BgSteel,
    onBackground = WeldColors.TextPrimary,
    surface = WeldColors.CardSteel,
    onSurface = WeldColors.TextPrimary,
    surfaceVariant = WeldColors.ElevatedSteel,
    onSurfaceVariant = WeldColors.TextSecondary,
    error = WeldColors.DefectCrimson,
    onError = Color.White,
    outline = WeldColors.BorderSteel
)

@Composable
fun WeldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WeldLightColorScheme,
        typography = WeldTypography,
        content = content
    )
}
