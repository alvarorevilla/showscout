package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery

/** The blank field, which shows the highly rated list. */
internal const val BLANK_QUERY = ""

/**
 * The search screen's state; the field's text lives in its `TextFieldState`, not here.
 *
 * @property query the normalized query [content] belongs to.
 */
internal data class SearchState(
    val query: String = BLANK_QUERY,
    val content: SearchContent = SearchContent.Loading,
    val isOffline: Boolean = false
)

/** [SearchState.content] if it belongs to [fieldText], else that text's waiting content. */
internal fun SearchState.contentFor(fieldText: CharSequence): SearchContent {
    // hardening: closes the one-frame gap between a write to the field and the state following it
    val fieldQuery = SearchQuery.normalize(fieldText.toString())
    return if (fieldQuery == query) content else waitingContent(fieldQuery)
}

internal fun waitingContent(query: String): SearchContent =
    if (SearchQuery.parse(query) == SearchQuery.Parsed.TooShort) {
        SearchContent.TooShort
    } else {
        SearchContent.Loading
    }
