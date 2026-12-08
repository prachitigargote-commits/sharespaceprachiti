package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class ShareSpaceColors(
    val canvas: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceMuted: Color,
    val border: Color,
    val borderSubtle: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentPressed: Color,
    val accentTint: Color,
    val onAccent: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val info: Color,
    val infoBg: Color,
    val isDark: Boolean
)

val LightShareSpaceColors = ShareSpaceColors(
    canvas = CanvasLight,
    surface = SurfaceLight,
    surfaceSubtle = SurfaceSubtleLight,
    surfaceMuted = SurfaceMutedLight,
    border = BorderHairlineLight,
    borderSubtle = BorderSubtleLight,
    inkPrimary = InkPrimaryLight,
    inkSecondary = InkSecondaryLight,
    inkMuted = InkMutedLight,
    accent = AccentEmerald,
    accentPressed = AccentEmeraldPressed,
    accentTint = AccentEmeraldTintLight,
    onAccent = Color.White,
    success = SemanticSuccessLight,
    successBg = SemanticSuccessBgLight,
    warning = SemanticWarningLight,
    warningBg = SemanticWarningBgLight,
    danger = SemanticDangerLight,
    dangerBg = SemanticDangerBgLight,
    info = SemanticInfoLight,
    infoBg = SemanticInfoBgLight,
    isDark = false
)

val DarkShareSpaceColors = ShareSpaceColors(
    canvas = CanvasDark,
    surface = SurfaceDark,
    surfaceSubtle = SurfaceSubtleDark,
    surfaceMuted = SurfaceMutedDark,
    border = BorderHairlineDark,
    borderSubtle = BorderSubtleDark,
    inkPrimary = InkPrimaryDark,
    inkSecondary = InkSecondaryDark,
    inkMuted = InkMutedDark,
    accent = AccentEmeraldDark,
    accentPressed = AccentEmerald,
    accentTint = AccentEmeraldTintDark,
    onAccent = Color(0xFF0A1412),
    success = SemanticSuccessDark,
    successBg = SemanticSuccessBgDark,
    warning = SemanticWarningDark,
    warningBg = SemanticWarningBgDark,
    danger = SemanticDangerDark,
    dangerBg = SemanticDangerBgDark,
    info = SemanticInfoDark,
    infoBg = SemanticInfoBgDark,
    isDark = true
)

val LocalShareSpaceColors = staticCompositionLocalOf { LightShareSpaceColors }

object ShareSpaceTokens {
    val RadiusSm = 6.dp
    val RadiusMd = 10.dp
    val RadiusLg = 14.dp
    val RadiusXl = 18.dp
    val SpaceXs = 6.dp
    val SpaceSm = 10.dp
    val SpaceMd = 16.dp
    val SpaceLg = 24.dp
    val SpaceXl = 36.dp
    val PagePadding = 18.dp
}

private val M3LightScheme = lightColorScheme(
    primary = AccentEmerald,
    onPrimary = Color.White,
    primaryContainer = AccentEmeraldTintLight,
    onPrimaryContainer = AccentEmeraldPressed,
    secondary = InkPrimaryLight,
    onSecondary = Color.White,
    background = CanvasLight,
    onBackground = InkPrimaryLight,
    surface = SurfaceLight,
    onSurface = InkPrimaryLight,
    surfaceVariant = SurfaceSubtleLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = BorderHairlineLight,
    outlineVariant = BorderSubtleLight,
    error = SemanticDangerLight,
    onError = Color.White
)

private val M3DarkScheme = darkColorScheme(
    primary = AccentEmeraldDark,
    onPrimary = Color(0xFF0A1412),
    primaryContainer = AccentEmeraldTintDark,
    onPrimaryContainer = AccentEmeraldDark,
    secondary = InkPrimaryDark,
    onSecondary = CanvasDark,
    background = CanvasDark,
    onBackground = InkPrimaryDark,
    surface = SurfaceDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = SurfaceSubtleDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = BorderHairlineDark,
    outlineVariant = BorderSubtleDark,
    error = SemanticDangerDark,
    onError = Color(0xFF1F0C0C)
)

object SSTheme {
    val colors: ShareSpaceColors
        @Composable get() = LocalShareSpaceColors.current
}

@Composable
fun ShareSpaceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkShareSpaceColors else LightShareSpaceColors
    val m3Scheme = if (darkTheme) M3DarkScheme else M3LightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalShareSpaceColors provides extendedColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = ShareSpaceTypography,
            content = content
        )
    }
}
