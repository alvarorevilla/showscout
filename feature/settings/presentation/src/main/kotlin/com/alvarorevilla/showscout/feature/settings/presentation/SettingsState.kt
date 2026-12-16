package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode

/**
 * [stored] is what the store reports, `null` until read: the splash stays until then, so the stored
 * theme never flashes. [chosenMode] is the user's last choice, shown over the store until the write
 * of that last tap ([latestTap]) has returned ([writtenTap]) and the store holds it: earlier writes
 * landing in between never show (taps A, B, A never flash B). A write that fails never stores it,
 * so the choice stays for the session. Internal: the app reads only [settings], through
 * `ThemeSettings`, so the tap counters cannot be set from outside.
 */
internal data class SettingsState(
    val stored: AppSettings? = null,
    val chosenMode: ThemeMode? = null,
    val latestTap: Int = 0,
    val writtenTap: Int = 0
) {
    /**
     * What the app shows: the stored settings with the pending choice on top; `null` until read.
     */
    val settings: AppSettings?
        get() = stored?.let { read -> chosenMode?.let { read.copy(themeMode = it) } ?: read }
}
