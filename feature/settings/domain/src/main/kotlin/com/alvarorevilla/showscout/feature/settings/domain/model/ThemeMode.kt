package com.alvarorevilla.showscout.feature.settings.domain.model

/**
 * How the app picks its theme: [System] follows the phone until the user chooses [Light] or
 * [Dark]. *Rejected:* a `Boolean?` whose `null` would mean "follow the system", a third state
 * every reader would have to remember.
 */
enum class ThemeMode {
    System,
    Light,
    Dark;

    /** The theme to show: the chosen one, else the system's. The single place this rule lives. */
    internal fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}
