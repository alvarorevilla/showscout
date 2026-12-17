package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/** The brand theme, no dynamic color; light and dark switch in one frame, with no gray fade. */
@Composable
fun ScoutTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) ScoutDarkColorScheme else ScoutLightColorScheme,
        typography = ScoutTypography,
        content = content
    )
}

/** Material's roles and the app's spacing for features, which never import Material. */
object ScoutTheme {
    val typography: Typography
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.typography

    val colors: ColorScheme
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.colorScheme

    /** Material's defaults: `extraSmall` 4 dp corners (small images), `small` 8 dp (the poster). */
    val shapes: Shapes
        @Composable
        @ReadOnlyComposable
        get() = MaterialTheme.shapes

    val spacing: ScoutSpacing = ScoutSpacing
}
