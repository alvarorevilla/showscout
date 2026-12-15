package com.alvarorevilla.showscout.feature.shows.presentation.search

/** The blank field: the start screen, which shows the top-rated list. */
internal const val EMPTY_QUERY = ""

/**
 * Render model of the search screen, produced only by `SearchViewModel.reduce`. The field's text is
 * not in it: the field's `TextFieldState` owns the text, so typing never waits for a state.
 *
 * @property query the normalized query [content] belongs to (blank for the top-rated list); the
 *   reducer drops every result of another query, so the screen draws [content] as is.
 */
internal data class SearchState(
    val query: String = EMPTY_QUERY,
    val content: SearchContent = SearchContent.Loading
)
