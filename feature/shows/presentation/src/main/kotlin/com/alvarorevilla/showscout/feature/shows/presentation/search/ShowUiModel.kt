package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.feature.shows.domain.model.Show

private const val SUBTITLE_SEPARATOR = " · "
private const val GENRE_SEPARATOR = ", "

/**
 * One search-result row, already formatted. Nullable fields mean "do not show this element",
 * never a placeholder value.
 */
data class ShowUiModel(
    /** Stable key for the list and payload of the navigation. */
    val id: Int,
    val name: String,
    /** "2012 · Drama, Comedy"; missing parts are omitted, `null` when there are none. */
    val subtitle: String?,
    /** Formatted by the UI in the user's language ("8.0" / "8,0"). */
    val rating: Double?,
    val posterUrl: String?
)

/** Builds the row; no dangling separators when the year or the genres are missing. */
internal fun Show.toUiModel() = ShowUiModel(
    id = id,
    name = name,
    subtitle = listOfNotNull(
        premiered?.year?.toString(),
        genres.takeIf { it.isNotEmpty() }?.joinToString(GENRE_SEPARATOR)
    ).takeIf { it.isNotEmpty() }?.joinToString(SUBTITLE_SEPARATOR),
    rating = rating,
    posterUrl = posterSmallUrl
)
