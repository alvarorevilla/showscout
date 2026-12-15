package com.alvarorevilla.showscout.feature.shows.presentation.detail

/**
 * Render model of the detail screen, produced only by `DetailViewModel.reduce`.
 *
 * @property isOffline whether the device is offline, as the network monitor last said while the
 *   screen was observed; only then does a network error promise to retry by itself.
 */
internal data class DetailState(
    val content: DetailContent = DetailContent.Starting,
    val isOffline: Boolean = false
)
