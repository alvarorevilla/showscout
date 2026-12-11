package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings

/**
 * [settings] is `null` until read: the splash stays until then, so the stored theme never flashes.
 */
data class SettingsState(val settings: AppSettings? = null)
