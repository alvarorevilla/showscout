package com.alvarorevilla.showscout.feature.settings.domain.model

/**
 * How the app picks its theme: [System] follows the phone until the user chooses [Light] or
 * [Dark]. *Rejected:* a `Boolean?` whose `null` meant "follow the system", a third state every
 * reader had to remember.
 */
public enum class ThemeMode {
    System,
    Light,
    Dark;

    /** The theme to show: the chosen one, else the system's. The single place this rule lives. */
    public fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}
