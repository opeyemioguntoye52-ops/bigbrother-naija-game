package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LagosBroadcastColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = Obsidian,
    primaryContainer = AntiqueGoldMuted,
    onPrimaryContainer = EditorialOffWhite,
    secondary = WarmTerracotta,
    onSecondary = EditorialOffWhite,
    secondaryContainer = DeepEmerald,
    onSecondaryContainer = EditorialOffWhite,
    tertiary = EmeraldBright,
    onTertiary = EditorialOffWhite,
    background = Obsidian,
    onBackground = EditorialOffWhite,
    surface = ObsidianSurface,
    onSurface = EditorialOffWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = WarmSandMuted,
    outline = ObsidianBorder,
    error = BroadcastCrimson,
    onError = EditorialOffWhite
)

private val LagosShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun LagosHouseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LagosBroadcastColorScheme,
        typography = LagosTypography,
        shapes = LagosShapes,
        content = content
    )
}
