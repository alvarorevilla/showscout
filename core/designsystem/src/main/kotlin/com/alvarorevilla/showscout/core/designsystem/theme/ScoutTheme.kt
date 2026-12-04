package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.luminance

/**
 * The app theme. Every screen and preview is wrapped in it; features never use `MaterialTheme`
 * directly. Always the brand palette and type: no dynamic (wallpaper) color, so the app looks the
 * same on every phone (owner decision).
 *
 * @param darkTheme follows the system setting by default.
 */
@Composable
fun ScoutTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) ScoutDarkColorScheme else ScoutLightColorScheme,
        typography = ScoutTypography,
        content = content
    )
}

/** Below it, a background is dark: graphite is ~0.006, off-white ~0.95. */
private const val DARK_LUMINANCE = 0.5f

/**
 * The theme values features read (`ScoutTheme.typography.titleMedium`, `ScoutTheme.colors.primary`).
 * Features never import Material; through this object they still use the same roles, so text and
 * color follow the theme and dark mode.
 */
object ScoutTheme {
    /**
     * `true` when the dark theme is the one applied (the app's choice may differ from the system's),
     * read from the background: the theme switch shows and toggles it.
     */
    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE

    val typography: Typography
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.typography

    val colors: ColorScheme
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme
}
