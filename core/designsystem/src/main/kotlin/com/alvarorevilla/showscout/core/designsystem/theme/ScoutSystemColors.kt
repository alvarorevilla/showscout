package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.ui.graphics.toArgb

/** Light navigation bar scrim: the off-white background at 90 %. */
private const val LIGHT_SCRIM_ALPHA = 0.9f

/** Dark navigation bar scrim: the graphite background at 50 %. */
private const val DARK_SCRIM_ALPHA = 0.5f

/**
 * The colors Android draws outside Compose, from the same palette as [ScoutTheme], as ARGB ints for
 * the platform APIs (window background, `SystemBarStyle`). The XML colors for the splash and the
 * launcher icon live next to them (`scout_colors.xml`); ScoutSystemColorsTest keeps them equal.
 * Now in Android keeps its scrims in MainActivity because they are the platform defaults; these
 * are brand colors, so they belong here.
 */
public object ScoutSystemColors {
    /** Behind Compose: the theme's background, so nothing else ever shows (start, theme switch). */
    public fun windowBackground(dark: Boolean): Int = (if (dark) Graphite else OffWhite).toArgb()

    /** Behind the 3-button navigation bar: the background, translucent, over the content. */
    public fun navigationBarScrim(dark: Boolean): Int {
        val scrim = if (dark) {
            Graphite.copy(alpha = DARK_SCRIM_ALPHA)
        } else {
            OffWhite.copy(alpha = LIGHT_SCRIM_ALPHA)
        }
        return scrim.toArgb()
    }
}
