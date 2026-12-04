package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * The app theme. Every screen and preview is wrapped in it; features never use `MaterialTheme`
 * directly. Always the brand palette and type: no dynamic (wallpaper) color, so the app looks the
 * same on every phone (owner decision). Switching light and dark fades the colors over [THEME_FADE_MS].
 *
 * @param darkTheme follows the system setting by default.
 */
@Composable
fun ScoutTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = (if (darkTheme) ScoutDarkColorScheme else ScoutLightColorScheme).animated(),
        typography = ScoutTypography,
        content = content
    )
}

/** Light ↔ dark crossfade: short enough to feel immediate, long enough not to flash. */
const val THEME_FADE_MS = 300

/** Every role animated towards its new value, so a theme switch fades instead of jumping. */
@Composable
private fun ColorScheme.animated(): ColorScheme = copy(
    primary = fade(primary),
    onPrimary = fade(onPrimary),
    primaryContainer = fade(primaryContainer),
    onPrimaryContainer = fade(onPrimaryContainer),
    inversePrimary = fade(inversePrimary),
    secondary = fade(secondary),
    onSecondary = fade(onSecondary),
    secondaryContainer = fade(secondaryContainer),
    onSecondaryContainer = fade(onSecondaryContainer),
    tertiary = fade(tertiary),
    onTertiary = fade(onTertiary),
    tertiaryContainer = fade(tertiaryContainer),
    onTertiaryContainer = fade(onTertiaryContainer),
    background = fade(background),
    onBackground = fade(onBackground),
    surface = fade(surface),
    onSurface = fade(onSurface),
    surfaceVariant = fade(surfaceVariant),
    onSurfaceVariant = fade(onSurfaceVariant),
    surfaceTint = fade(surfaceTint),
    inverseSurface = fade(inverseSurface),
    inverseOnSurface = fade(inverseOnSurface),
    error = fade(error),
    onError = fade(onError),
    errorContainer = fade(errorContainer),
    onErrorContainer = fade(onErrorContainer),
    outline = fade(outline),
    outlineVariant = fade(outlineVariant),
    scrim = fade(scrim),
    surfaceBright = fade(surfaceBright),
    surfaceDim = fade(surfaceDim),
    surfaceContainer = fade(surfaceContainer),
    surfaceContainerHigh = fade(surfaceContainerHigh),
    surfaceContainerHighest = fade(surfaceContainerHighest),
    surfaceContainerLow = fade(surfaceContainerLow),
    surfaceContainerLowest = fade(surfaceContainerLowest)
)

@Composable
private fun fade(target: Color): Color = animateColorAsState(target, tween(THEME_FADE_MS)).value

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
