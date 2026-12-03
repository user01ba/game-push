package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DevilColorScheme = darkColorScheme(
    primary = DevilEyesOrange,
    onPrimary = DevilCrimsonDark,
    primaryContainer = DevilBloodRed,
    onPrimaryContainer = DevilAmberLight,
    secondary = DevilGold,
    onSecondary = DevilCrimsonDark,
    secondaryContainer = DevilCrimsonCard,
    onSecondaryContainer = DevilTextPrimary,
    tertiary = DevilEmerald,
    onTertiary = DevilCrimsonDark,
    background = DevilCrimsonDark,
    onBackground = DevilTextPrimary,
    surface = DevilCrimsonSurface,
    onSurface = DevilTextPrimary,
    surfaceVariant = DevilCrimsonCard,
    onSurfaceVariant = DevilTextSecondary,
    error = DevilDanger,
    onError = DevilCrimsonDark,
    outline = DevilOutline,
)

private val DevilShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DevilTrapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DevilColorScheme,
        typography = AppTypography,
        shapes = DevilShapes,
        content = content,
    )
}
