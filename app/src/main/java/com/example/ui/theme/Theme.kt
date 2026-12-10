package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class GPBankaExtendedColors(
    val isDark: Boolean,
    val backgroundCanvas: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val glassFill: Color,
    val islandSurface: Color,
    val borderStrokeStart: Color,
    val borderStrokeEnd: Color,
    val hairlineBorder: Color,
    val primaryAccent: Color,
    val cyanAccent: Color,
    val amberAccent: Color,
    val emeraldLive: Color,
    val roseVideo: Color,
    val violetAccent: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val blueprintGridLine: Color,
    val blueprintCircuitGlow: Color,
    val heroCardStart: Color,
    val heroCardMid: Color,
    val heroCardEnd: Color,
    val ambientGlowIndigo: Color,
    val ambientGlowCyan: Color,
    val ambientGlowAmber: Color,
) {
    val gradientBorderBrush: Brush
        get() = Brush.linearGradient(listOf(borderStrokeStart, borderStrokeEnd))

    val primaryGradientBrush: Brush
        get() = Brush.linearGradient(listOf(primaryAccent, cyanAccent))
}

private val DarkExtendedColors = GPBankaExtendedColors(
    isDark = true,
    backgroundCanvas = MidnightNavy,
    cardSurface = MidnightSurface,
    cardSurfaceElevated = MidnightSurfaceElevated,
    glassFill = MidnightGlassFill,
    islandSurface = MidnightIslandFill,
    borderStrokeStart = MidnightBorderStart,
    borderStrokeEnd = MidnightBorderEnd,
    hairlineBorder = MidnightHairline,
    primaryAccent = ElectricIndigoGlow,
    cyanAccent = LuminousCyanBright,
    amberAccent = WarmAmberGlow,
    emeraldLive = EmeraldLive,
    roseVideo = RosePulse,
    violetAccent = VioletSpark,
    primaryText = IceWhite,
    secondaryText = SlateMist,
    mutedText = SlateDim,
    blueprintGridLine = Color(0x1F38BDF8),
    blueprintCircuitGlow = Color(0x5522D3EE),
    heroCardStart = Color(0xFF102044),
    heroCardMid = Color(0xFF0E1B38),
    heroCardEnd = Color(0xFF0A2438),
    ambientGlowIndigo = Color(0x402563EB),
    ambientGlowCyan = Color(0x3306B6D4),
    ambientGlowAmber = Color(0x2EF59E0B),
)

private val LightExtendedColors = GPBankaExtendedColors(
    isDark = false,
    backgroundCanvas = CrispPorcelain,
    cardSurface = PurePorcelain,
    cardSurfaceElevated = PorcelainSurfaceVariant,
    glassFill = PorcelainGlassFill,
    islandSurface = PorcelainIslandFill,
    borderStrokeStart = PorcelainBorderStart,
    borderStrokeEnd = PorcelainBorderEnd,
    hairlineBorder = PorcelainHairline,
    primaryAccent = ElectricRoyalIndigo,
    cyanAccent = LuminousCyan,
    amberAccent = WarmAmberGold,
    emeraldLive = EmeraldLive,
    roseVideo = RosePulse,
    violetAccent = VioletSpark,
    primaryText = InkNavy,
    secondaryText = SlateInk,
    mutedText = SubtleInk,
    blueprintGridLine = Color(0x2438BDF8),
    blueprintCircuitGlow = Color(0x6606B6D4),
    heroCardStart = Color(0xFF0E2356),
    heroCardMid = Color(0xFF153478),
    heroCardEnd = Color(0xFF0B3A53),
    ambientGlowIndigo = Color(0x282563EB),
    ambientGlowCyan = Color(0x2406B6D4),
    ambientGlowAmber = Color(0x26F59E0B),
)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricRoyalIndigo,
    onPrimary = IceWhite,
    primaryContainer = Color(0xFF172D63),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = LuminousCyan,
    onSecondary = MidnightDeepest,
    secondaryContainer = Color(0xFF0D3547),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = WarmAmberGold,
    onTertiary = MidnightDeepest,
    tertiaryContainer = Color(0xFF422C08),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = MidnightNavy,
    onBackground = IceWhite,
    surface = MidnightSurface,
    onSurface = IceWhite,
    surfaceVariant = MidnightSurfaceElevated,
    onSurfaceVariant = SlateMist,
    outline = MidnightHairline,
    outlineVariant = Color(0xFF192642),
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricRoyalIndigo,
    onPrimary = PurePorcelain,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0F2557),
    secondary = LuminousCyan,
    onSecondary = PurePorcelain,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = WarmAmberGold,
    onTertiary = InkNavy,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = CrispPorcelain,
    onBackground = InkNavy,
    surface = PurePorcelain,
    onSurface = InkNavy,
    surfaceVariant = PorcelainSurfaceVariant,
    onSurfaceVariant = SlateInk,
    outline = PorcelainHairline,
    outlineVariant = Color(0xFFE2E8F0),
)

val GPBankaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val LocalGPBankaColors = staticCompositionLocalOf { DarkExtendedColors }

object GPBankaThemeTokens {
    val colors: GPBankaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGPBankaColors.current
}

@Composable
fun GPBankaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalGPBankaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GPBankaTypography,
            shapes = GPBankaShapes,
            content = content,
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    GPBankaTheme(darkTheme = darkTheme, content = content)
}
