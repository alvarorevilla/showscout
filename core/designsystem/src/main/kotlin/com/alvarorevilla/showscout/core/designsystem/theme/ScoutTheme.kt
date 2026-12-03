package com.alvarorevilla.showscout.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

/**
 * The app theme. Every screen and preview is wrapped in it; features never use `MaterialTheme`
 * directly.
 *
 * @param darkTheme follows the system setting by default.
 * @param dynamicColor uses the wallpaper-based palette on Android 12+ (Material You). Previews and
 *   screenshot tests pass `false` so their output does not depend on the device.
 */
@Composable
fun ScoutTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = scoutColorScheme(darkTheme = darkTheme, dynamicColor = dynamicColor),
        content = content
    )
}

/** Dynamic color where the platform supports it; the brand palette otherwise. */
@Composable
private fun scoutColorScheme(darkTheme: Boolean, dynamicColor: Boolean): ColorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    darkTheme -> ScoutDarkColorScheme

    else -> ScoutLightColorScheme
}

/**
 * The theme values features read (`ScoutTheme.typography.titleMedium`, `ScoutTheme.colors.primary`).
 * Features never import Material; through this object they still use the same roles, so text and
 * color follow the theme, dynamic color and dark mode.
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
