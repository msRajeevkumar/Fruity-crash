package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FruityLightColorScheme = lightColorScheme(
    primary = CandyLightPrimary,
    onPrimary = CandyLightOnPrimary,
    primaryContainer = CandyLightPrimaryContainer,
    onPrimaryContainer = CandyLightOnPrimaryContainer,
    secondary = CandyLightSecondary,
    onSecondary = CandyLightOnSecondary,
    secondaryContainer = CandyLightSecondaryContainer,
    onSecondaryContainer = CandyLightOnSecondaryContainer,
    tertiary = CandyLightTertiary,
    onTertiary = CandyLightOnTertiary,
    background = CandyLightBackground,
    onBackground = CandyLightOnBackground,
    surface = CandyLightSurface,
    onSurface = CandyLightOnSurface,
    surfaceVariant = CandyLightSurfaceVariant,
    onSurfaceVariant = CandyLightOnSurfaceVariant,
    outline = CandyLightOutline,
    error = CandyLightError,
)

val FruityShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FruityCrashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FruityLightColorScheme,
        typography = AppTypography,
        shapes = FruityShapes,
        content = content
    )
}
