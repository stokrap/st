package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val SnakeDarkColorScheme = darkColorScheme(
    primary = NeonEmerald,
    onPrimary = SpaceBg,
    primaryContainer = PanelElevated,
    onPrimaryContainer = NeonEmerald,
    secondary = NeonCyan,
    onSecondary = SpaceBg,
    secondaryContainer = PanelGlass,
    onSecondaryContainer = NeonCyan,
    tertiary = GoldCrystal,
    onTertiary = SpaceBg,
    error = CrimsonFood,
    onError = TextPrimary,
    background = SpaceBg,
    onBackground = TextPrimary,
    surface = PanelElevated,
    onSurface = TextPrimary,
    surfaceVariant = PanelGlass,
    onSurfaceVariant = TextMuted,
    outline = BorderCyan,
)

private val SnakeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun Snake3DTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SnakeDarkColorScheme,
        typography = SnakeTypography,
        shapes = SnakeShapes,
        content = content,
    )
}
