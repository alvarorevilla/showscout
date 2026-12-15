package com.alvarorevilla.showscout.feature.settings.presentation.testing

import android.content.Context
import com.alvarorevilla.showscout.feature.settings.presentation.R

/**
 * The theme switch's label while [darkTheme] is the theme on screen, read from the module's
 * strings as TalkBack reads it. One helper for the switch's own tests and the app's E2E test.
 */
public fun themeSwitchLabel(context: Context, darkTheme: Boolean): String {
    val light = context.getString(R.string.settings_theme_light)
    val dark = context.getString(R.string.settings_theme_dark)
    return if (darkTheme) {
        context.getString(R.string.settings_theme_switch, dark, light)
    } else {
        context.getString(R.string.settings_theme_switch, light, dark)
    }
}
