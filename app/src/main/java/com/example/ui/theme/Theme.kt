package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberpunkDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = CyberObsidian,
    primaryContainer = CyberSurfaceElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonViolet,
    onSecondary = CyberObsidian,
    secondaryContainer = ColorTokens.VioletContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonGreen,
    onTertiary = CyberObsidian,
    tertiaryContainer = ColorTokens.GreenContainer,
    onTertiaryContainer = NeonGreen,
    background = CyberObsidian,
    onBackground = TextPrimary,
    surface = CyberPanelDark,
    onSurface = TextPrimary,
    surfaceVariant = CyberSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CyberObsidian,
    surfaceContainerLow = CyberPanelDark,
    surfaceContainer = CyberSurface,
    surfaceContainerHigh = CyberSurfaceElevated,
    surfaceContainerHighest = ColorTokens.HighestSurface,
    outline = CyberBorder,
    outlineVariant = CyberBorderGlow,
    error = NeonCrimson,
    onError = TextPrimary,
    errorContainer = ColorTokens.ErrorContainer,
    onErrorContainer = NeonCrimson
)

private object ColorTokens {
    val VioletContainer = androidx.compose.ui.graphics.Color(0xFF281945)
    val GreenContainer = androidx.compose.ui.graphics.Color(0xFF0A2E1F)
    val HighestSurface = androidx.compose.ui.graphics.Color(0xFF222D47)
    val ErrorContainer = androidx.compose.ui.graphics.Color(0xFF3A101C)
}

val DuckyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DuckyScriptStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberpunkDarkColorScheme,
        typography = DuckyTypography,
        shapes = DuckyShapes,
        content = content
    )
}
