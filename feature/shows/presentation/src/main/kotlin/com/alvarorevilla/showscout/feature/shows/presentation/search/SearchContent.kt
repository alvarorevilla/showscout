package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.ui.error.ErrorUi

/**
 * The single visible body of the search screen. Exactly one case at a time, so contradictory
 * states (loading and error at once) cannot be represented.
 */
internal sealed interface SearchContent {
    /**
     * Blank query: the top-rated shows, so the app shows what it does from the start. Empty only if
     * no show has a rating: then the hint and the TVMaze credit.
     */
    data class TopRated(val shows: List<ShowUiModel>) : SearchContent

    /** One character: tells the user why nothing is searched yet. */
    data object TooShort : SearchContent

    /**
     * The skeleton: from the moment the text changes, or from the start with a restored query,
     * until the answer (strict: the previous content never stays under a new text). On a Retry the
     * error stays for the loading delay (`LOADING_DELAY_MS`) first, so a fast answer never flashes
     * it.
     */
    data object Loading : SearchContent

    /** The search for [query] (the trimmed text in the field) succeeded with no results. */
    data class Empty(val query: String) : SearchContent

    data class Success(val shows: List<ShowUiModel>) : SearchContent

    /** Message and recovery (Retry, retry when online) resolved from the `DataError`. */
    data class Error(val error: ErrorUi) : SearchContent
}
