package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalMayaTheme = staticCompositionLocalOf { MayaThemeRegistry.presets.first() }

val MayaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MayaAiTheme(
    preset: MayaThemePreset = MayaThemeRegistry.presets.first(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (preset.isLight) {
        lightColorScheme(
            primary = preset.primary,
            onPrimary = Color.White,
            primaryContainer = preset.primary.copy(alpha = 0.14f),
            onPrimaryContainer = preset.primary,
            secondary = preset.secondary,
            onSecondary = Color.White,
            secondaryContainer = preset.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = preset.secondary,
            tertiary = preset.tertiary,
            background = preset.background,
            onBackground = preset.onBackground,
            surface = preset.surface,
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceElevated,
            onSurfaceVariant = preset.onSurfaceVariant,
            outline = preset.primary.copy(alpha = 0.25f)
        )
    } else {
        darkColorScheme(
            primary = preset.primary,
            onPrimary = Color(0xFF040914),
            primaryContainer = preset.primary.copy(alpha = 0.18f),
            onPrimaryContainer = preset.primary,
            secondary = preset.secondary,
            onSecondary = Color.White,
            secondaryContainer = preset.secondary.copy(alpha = 0.18f),
            onSecondaryContainer = preset.secondary,
            tertiary = preset.tertiary,
            background = preset.background,
            onBackground = preset.onBackground,
            surface = preset.surface,
            onSurface = preset.onBackground,
            surfaceVariant = preset.surfaceElevated,
            onSurfaceVariant = preset.onSurfaceVariant,
            outline = preset.primary.copy(alpha = 0.28f)
        )
    }

    CompositionLocalProvider(LocalMayaTheme provides preset) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MayaShapes,
            content = content
        )
    }
}
