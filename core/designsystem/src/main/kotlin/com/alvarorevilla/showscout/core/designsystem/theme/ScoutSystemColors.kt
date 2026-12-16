package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.ui.graphics.toArgb

private const val LIGHT_SCRIM_ALPHA = 0.9f

private const val DARK_SCRIM_ALPHA = 0.5f

/** The palette's colors Android draws outside Compose. See decision "Colors outside Compose". */
object ScoutSystemColors {
    /** The theme's background, so nothing else shows at start or on a light/dark change. */
    fun windowBackground(dark: Boolean): Int = (if (dark) Graphite else OffWhite).toArgb()

    /** Behind the 3-button navigation bar. */
    fun navigationBarScrim(dark: Boolean): Int {
        val scrim = if (dark) {
            Graphite.copy(alpha = DARK_SCRIM_ALPHA)
        } else {
            OffWhite.copy(alpha = LIGHT_SCRIM_ALPHA)
        }
        return scrim.toArgb()
    }
}
