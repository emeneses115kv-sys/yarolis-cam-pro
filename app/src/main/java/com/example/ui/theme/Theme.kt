package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val YarolisDarkColorScheme = darkColorScheme(
    primary = YarolisCyan,
    onPrimary = YarolisOnCyan,
    primaryContainer = YarolisCyanContainer,
    onPrimaryContainer = YarolisOnCyanContainer,
    secondary = YarolisRose,
    onSecondary = YarolisOnRose,
    secondaryContainer = YarolisRoseContainer,
    onSecondaryContainer = YarolisOnRoseContainer,
    tertiary = YarolisChampagne,
    onTertiary = YarolisOnChampagne,
    error = YarolisError,
    onError = YarolisOnError,
    background = YarolisBackground,
    onBackground = YarolisOnBackground,
    surface = YarolisSurface,
    onSurface = YarolisOnSurface,
    surfaceVariant = YarolisSurfaceContainer,
    onSurfaceVariant = YarolisOnSurfaceVariant,
    surfaceContainerLowest = YarolisSurfaceLowest,
    surfaceContainerLow = YarolisSurfaceLow,
    surfaceContainer = YarolisSurfaceContainer,
    surfaceContainerHigh = YarolisSurfaceHigh,
    surfaceContainerHighest = YarolisSurfaceHighest,
    outline = YarolisOutline,
    outlineVariant = YarolisOutlineVariant
)

val YarolisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YarolisCamProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = YarolisDarkColorScheme,
        typography = YarolisTypography,
        shapes = YarolisShapes,
        content = content
    )
}
