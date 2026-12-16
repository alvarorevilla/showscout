package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/**
 * The app theme. Every screen and preview is wrapped in it; features never use `MaterialTheme`
 * directly. Always the brand palette and type: no dynamic (wallpaper) color, so the app looks the
 * same on every phone, as most brand-led apps do. Light and dark switch in one frame, as the
 * system's own switch does: a per-color fade would turn the whole screen gray halfway.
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

/**
 * The theme values features read (`ScoutTheme.typography.titleMedium`,
 * `ScoutTheme.colors.primary`). Features never import Material; through this object they still use
 * the same roles, so text and color follow the theme and dark mode.
 */
object ScoutTheme {
    val typography: Typography
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.typography

    val colors: ColorScheme
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme
}
