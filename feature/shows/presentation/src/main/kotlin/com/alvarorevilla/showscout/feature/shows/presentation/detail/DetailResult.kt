package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * What changes the detail state, dispatched only by `DetailViewModel`. See decision "Internal
 * results".
 */
internal sealed interface DetailResult {
    data object Loading : DetailResult

    data class Loaded(val show: Show) : DetailResult

    data class Failed(val error: DataError) : DetailResult

    data class ConnectivityChanged(val isOnline: Boolean) : DetailResult
}
