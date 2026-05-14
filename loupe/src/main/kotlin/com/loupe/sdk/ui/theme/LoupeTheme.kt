package com.loupe.sdk.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val DarkMaterialScheme = darkColorScheme(
    primary = DarkLoupeColors.accent,
    onPrimary = DarkLoupeColors.ink,
    surface = DarkLoupeColors.background,
    onSurface = DarkLoupeColors.ink,
    surfaceVariant = DarkLoupeColors.cardBackground,
    onSurfaceVariant = DarkLoupeColors.fog,
    outline = DarkLoupeColors.hairline,
    error = DarkLoupeColors.danger
)

private val LightMaterialScheme = lightColorScheme(
    primary = LightLoupeColors.accent,
    onPrimary = LightLoupeColors.ink,
    surface = LightLoupeColors.background,
    onSurface = LightLoupeColors.ink,
    surfaceVariant = LightLoupeColors.cardBackground,
    onSurfaceVariant = LightLoupeColors.fog,
    outline = LightLoupeColors.hairline,
    error = LightLoupeColors.danger
)

@Composable
fun LoupeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkLoupeColors else LightLoupeColors
    val materialScheme = if (darkTheme) DarkMaterialScheme else LightMaterialScheme

    CompositionLocalProvider(LocalLoupeColors provides colors) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
