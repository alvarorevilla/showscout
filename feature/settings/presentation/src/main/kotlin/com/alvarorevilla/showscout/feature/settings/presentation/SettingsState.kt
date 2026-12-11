package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings

/**
 * [settings] is `null` until read: the splash stays until then, so the stored theme never flashes.
 * [pendingDark] is the last theme chosen and not yet confirmed by the store: until the store
 * reports it, older writes that land in between are not shown (two quick taps never flash back).
 */
data class SettingsState(val settings: AppSettings? = null, val pendingDark: Boolean? = null)
