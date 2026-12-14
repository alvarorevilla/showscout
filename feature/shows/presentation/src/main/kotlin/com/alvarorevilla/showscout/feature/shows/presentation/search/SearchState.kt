package com.alvarorevilla.showscout.feature.shows.presentation.search

/** The blank field: the start screen, which shows the top-rated list. */
internal const val EMPTY_QUERY = ""

/**
 * Render model of the search screen, produced only by `SearchViewModel.reduce`. [query] is separate
 * from [content] so the text field never flickers while results load. [query] mirrors the field's
 * `TextFieldState` (owned by the ViewModel) for the reducer, which drops stale results by it, and
 * for the screen, which shows [content] only while it matches the field (`contentFor`).
 */
internal data class SearchState(
    val query: String = EMPTY_QUERY,
    val content: SearchContent = SearchContent.Loading
)
