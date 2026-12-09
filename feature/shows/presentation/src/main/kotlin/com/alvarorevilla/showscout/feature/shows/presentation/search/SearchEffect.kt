package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.annotation.StringRes

/** One-off actions of the search screen, delivered once; never part of the state. */
sealed interface SearchEffect {
    /** Only the id travels; the detail reads the show (usually from cache). */
    data class NavigateToDetail(val showId: Int, val name: String) : SearchEffect

    /** Transient message (snackbar), shown once. */
    data class ShowMessage(@StringRes val messageRes: Int) : SearchEffect
}
