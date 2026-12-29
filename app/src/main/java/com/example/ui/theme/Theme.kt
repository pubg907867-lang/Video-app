package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClipPulseColorScheme = darkColorScheme(
    primary = CoralPulse,
    onPrimary = PureWhite,
    primaryContainer = CoralPulseContainer,
    onPrimaryContainer = CoralPulseSoft,
    secondary = CyanWave,
    onSecondary = ObsidianVoid,
    secondaryContainer = CyanWaveContainer,
    onSecondaryContainer = CyanWave,
    tertiary = AmberGold,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = SoftWhite,
    surface = ObsidianSurface,
    onSurface = SoftWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianCard,
    surfaceContainerHighest = ObsidianOutline,
    outline = ObsidianOutline,
    outlineVariant = ObsidianCard,
    error = DangerRed,
    onError = PureWhite,
)

private val ClipPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ClipPulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClipPulseColorScheme,
        typography = AppTypography,
        shapes = ClipPulseShapes,
        content = content
    )
}
