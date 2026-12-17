package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberDarkColorScheme = darkColorScheme(
    primary = NeonEmerald,
    onPrimary = OnNeonInk,
    primaryContainer = DeepEmerald,
    onPrimaryContainer = MintInk,
    secondary = CyberCyan,
    onSecondary = OnCyanInk,
    secondaryContainer = DeepCyan,
    onSecondaryContainer = IceCyan,
    tertiary = ElectricViolet,
    onTertiary = OnVioletInk,
    tertiaryContainer = DeepViolet,
    onTertiaryContainer = SoftViolet,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceMid,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceMid,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = SteelBorder,
    outlineVariant = SteelBorder,
    error = CrimsonError,
    onError = ObsidianBg,
    errorContainer = DeepCrimson,
    onErrorContainer = SoftCrimson
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AmmarHackerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
