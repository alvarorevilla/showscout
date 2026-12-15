package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.error.ErrorUi
import com.alvarorevilla.showscout.core.ui.error.toErrorUi

/**
 * The single visible body of the search screen. Exactly one case at a time, so contradictory
 * states (loading and error at once) cannot be represented.
 */
internal sealed interface SearchContent {
    /**
     * Blank query: the highly rated shows, so the app shows what it does from the start. Empty only
     * if no show has a rating: then the hint and the TVMaze credit.
     */
    data class HighlyRated(val shows: List<ShowUiModel>) : SearchContent

    /** One character: tells the user why nothing is searched yet. */
    data object TooShort : SearchContent

    /**
     * The skeleton: from the moment the text changes, or from the start with a restored query,
     * until the answer (strict: the previous content never stays under a new text). On a Retry the
     * error stays for the loading delay (`LOADING_DELAY_MS`) first, so a fast answer never flashes
     * it.
     */
    data object Loading : SearchContent

    /** The search for [query] (the normalized text in the field) succeeded with no results. */
    data class Empty(val query: String) : SearchContent

    data class Success(val shows: List<ShowUiModel>) : SearchContent

    /**
     * The search failed with [cause]. The state keeps the domain error, so the ViewModel decides
     * the automatic retry from it ([DataError.isConnectivity]); [errorUi] is only what the screen
     * draws. *Rejected:* keeping only the [ErrorUi], which would make the render model the source
     * of the retry rule.
     */
    data class Error(val cause: DataError) : SearchContent {
        /**
         * Message and recovery (Retry, retry when online) to draw. Mapped once, not on every read;
         * derived, so not part of equality.
         */
        val errorUi: ErrorUi = cause.toErrorUi()
    }
}
