package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.ui.error.ErrorUi

/**
 * The single visible body of the search screen. Exactly one case at a time, so contradictory
 * states (loading and error at once) cannot be represented.
 */
sealed interface SearchContent {
    /**
     * Blank query: the top-rated shows, so the app shows what it does from the start. Empty only if
     * no show has a rating: then the hint and the TVMaze credit.
     */
    data class TopRated(val shows: List<ShowUiModel>) : SearchContent

    /** One character: tells the user why nothing is searched yet. */
    data object TooShort : SearchContent

    /** Only if the answer takes longer than 150 ms, so cache hits never flash the skeleton. */
    data object Loading : SearchContent

    /**
     * The search for [query] succeeded with no results. Carries the searched
     * text, not the field's: the user may have kept typing.
     */
    data class Empty(val query: String) : SearchContent

    data class Success(val shows: List<ShowUiModel>) : SearchContent

    /** Message and recovery (Retry, retry when online) resolved from the `DataError`. */
    data class Error(val error: ErrorUi) : SearchContent
}
