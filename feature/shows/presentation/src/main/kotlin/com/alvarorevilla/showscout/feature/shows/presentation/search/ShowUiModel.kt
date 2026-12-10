package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/**
 * One search-result row, already formatted. Nullable fields mean "do not show this element",
 * never a placeholder value.
 */
data class ShowUiModel(
    /** Stable key for the list and payload of the navigation. */
    val id: Int,
    val name: String,
    /** Premiere year; the row shows "2022 · Drama, Horror", omitting what is missing. */
    val year: Int?,
    /** As TVMaze sends them (English); the row shows them as received. */
    val genres: List<String>,
    /** Formatted by the UI with `AppLocale` ("7.8" on any phone). */
    val rating: Double?,
    val posterUrl: String?
)

/** Builds the row; formatting and translation belong to the UI. */
internal fun Show.toUiModel() = ShowUiModel(
    id = id,
    name = name,
    year = premiered?.year,
    genres = genres,
    rating = rating,
    posterUrl = posterSmallUrl
)
