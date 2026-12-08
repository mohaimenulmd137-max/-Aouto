package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ClipFlowDarkColorScheme = darkColorScheme(
    primary = CoralSpark,
    onPrimary = Color.White,
    primaryContainer = CoralSparkSoft,
    onPrimaryContainer = Color(0xFFFFDAD2),
    secondary = CyanPulse,
    onSecondary = Color(0xFF00201F),
    secondaryContainer = CyanPulseSoft,
    onSecondaryContainer = Color(0xFFB3F5F2),
    tertiary = AmberHighlight,
    onTertiary = Color(0xFF281800),
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHigh,
    outline = OutlineSubtle,
    outlineVariant = Color(0xFF232836),
    error = RoseError,
    onError = Color.White
)

private val ClipFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipFlowTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClipFlowDarkColorScheme,
        typography = ClipFlowTypography,
        shapes = ClipFlowShapes,
        content = content
    )
}
