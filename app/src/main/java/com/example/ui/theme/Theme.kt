package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalBluePadPalette = staticCompositionLocalOf { paletteForTheme(ControllerTheme.GLACIER_BLUE) }

@Composable
fun BluePadTheme(
    controllerTheme: ControllerTheme = ControllerTheme.GLACIER_BLUE,
    content: @Composable () -> Unit
) {
    val palette = paletteForTheme(controllerTheme)
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = Color.White,
        primaryContainer = palette.accentDeep,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.accentBright,
        onSecondary = Color(0xFF061020),
        background = palette.cockpitBgTop,
        onBackground = palette.textPrimary,
        surface = palette.bodyDarkTop,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.bodyDarkBottom,
        onSurfaceVariant = palette.textSecondary,
        error = palette.statusDisconnected,
        onError = Color.White,
        outline = palette.divider
    )

    CompositionLocalProvider(LocalBluePadPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BluePadTypography,
            content = content
        )
    }
}
