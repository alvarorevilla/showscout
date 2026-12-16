package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * Results of the load, dispatched only by `DetailViewModel` and read only by its reducer. Internal
 * and apart from [DetailEvent], so the screen cannot send one and no public signature carries the
 * domain [Show] or [DataError].
 */
internal sealed interface DetailResult {
    /** The answer takes longer than the loading delay: show the skeleton. */
    data object Loading : DetailResult

    data class Loaded(val show: Show) : DetailResult

    data class Failed(val error: DataError) : DetailResult

    /** The network monitor's value while observed: the error's note follows it. */
    data class ConnectivityChanged(val isOnline: Boolean) : DetailResult
}
