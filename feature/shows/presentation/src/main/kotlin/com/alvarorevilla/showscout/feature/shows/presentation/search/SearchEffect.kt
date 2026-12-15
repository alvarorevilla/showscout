package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.annotation.StringRes

/** One-off actions of the search screen, delivered once; never part of the state. */
internal sealed interface SearchEffect {
    /**
     * The id, which the detail reads the show by (from the detail cache while its entry is valid,
     * else the network), and the known name for its top bar.
     */
    data class NavigateToDetail(val showId: Int, val name: String) : SearchEffect

    /** Transient message (snackbar), shown once. */
    data class DisplayMessage(@StringRes val messageRes: Int) : SearchEffect
}
