package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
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

/** Material's roles for features, which never import Material. */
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
