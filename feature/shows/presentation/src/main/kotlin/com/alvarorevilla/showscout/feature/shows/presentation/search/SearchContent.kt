package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.error.ErrorUi
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.presentation.search.models.ShowUiModel

/** What the search screen shows under the field: one case at a time. */
internal sealed interface SearchContent {
    /** The blank query's list; empty only if no show has a rating. */
    data class HighlyRated(val shows: List<ShowUiModel>) : SearchContent

    data object TooShort : SearchContent

    /** From the moment the text changes until the answer; a Retry keeps the error for the delay. */
    data object Loading : SearchContent

    data class Empty(val query: String) : SearchContent

    data class Success(val shows: List<ShowUiModel>) : SearchContent

    /**
     * Keeps the domain [cause] for the retry rule; [errorUi] is only drawn. See decision "Retry
     * when online".
     */
    data class Error(val cause: DataError) : SearchContent {
        val errorUi: ErrorUi = cause.toErrorUi()
    }
}
