package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery

/** The blank field: the start screen, which shows the highly rated list. */
internal const val EMPTY_QUERY = ""

/**
 * Render model of the search screen, produced only by `SearchViewModel.reduce`. The field's text is
 * not in it: the field's `TextFieldState` owns the text, so typing never waits for a state.
 *
 * @property query the normalized query [content] belongs to (blank for the highly rated list); the
 *   reducer drops every result of another query.
 * @property isOffline whether the device is offline, as the network monitor last said while the
 *   screen was observed; only then does a network error promise to retry by itself.
 */
internal data class SearchState(
    val query: String = EMPTY_QUERY,
    val content: SearchContent = SearchContent.Loading,
    val isOffline: Boolean = false
)

/**
 * What the screen draws under a field showing [fieldText]: [SearchState.content] when it belongs
 * to that text, else what a new search of it shows while waiting ([waitingContent]). The state
 * follows the field at the snapshot apply, after the field already shows a write; this closes
 * that frame for every kind of write (typing, paste, the clear button, undo, a programmatic text),
 * so the screen never draws another text's content. The reducer still owns the content: this only
 * withholds it, it never makes one of its own beyond the waiting one.
 */
internal fun SearchState.contentFor(fieldText: CharSequence): SearchContent {
    val fieldQuery = SearchQuery.normalize(fieldText.toString())
    return if (fieldQuery == query) content else waitingContent(fieldQuery)
}

/** The content while [query]'s answer is pending: why nothing is searched, or the skeleton. */
internal fun waitingContent(query: String): SearchContent =
    if (SearchQuery.parse(query) == SearchQuery.Parsed.TooShort) {
        SearchContent.TooShort
    } else {
        SearchContent.Loading
    }
