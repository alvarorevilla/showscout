package com.alvarorevilla.showscout.feature.shows.presentation.search.models

import com.alvarorevilla.showscout.feature.shows.domain.model.Show

/** One list row with raw values the row formats; a `null` hides its element. */
internal data class ShowUiModel(
    val id: Int,
    val name: String,
    val year: Int?,
    val genres: List<String>,
    val rating: Double?,
    val posterUrl: String?
)

internal fun Show.toUiModel() = ShowUiModel(
    id = id,
    name = name,
    year = premiered?.year,
    genres = genres,
    rating = rating,
    posterUrl = posterSmallUrl
)
