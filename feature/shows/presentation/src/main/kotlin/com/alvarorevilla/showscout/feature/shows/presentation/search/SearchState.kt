package com.alvarorevilla.showscout.feature.shows.presentation.search

private const val EMPTY_QUERY = ""

/**
 * Render model of the search screen, produced only by `SearchViewModel.reduce`. [query] is
 * separate from [content] so the text field never flickers while results load.
 */
data class SearchState(
    val query: String = EMPTY_QUERY,
    val content: SearchContent = SearchContent.Loading
)
