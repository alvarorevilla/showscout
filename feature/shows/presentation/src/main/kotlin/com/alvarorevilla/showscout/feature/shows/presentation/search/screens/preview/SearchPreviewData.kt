package com.alvarorevilla.showscout.feature.shows.presentation.search.screens.preview

import com.alvarorevilla.showscout.feature.shows.presentation.search.models.ShowUiModel

private const val FROM_ID = 54723
private const val STRANGERS_ID = 40651
private const val FROM = "FROM"
private const val STRANGERS = "Strangers from Hell"
private const val FROM_YEAR = 2022
private const val STRANGERS_YEAR = 2019
private const val DRAMA = "Drama"
private const val HORROR = "Horror"
private const val SCIENCE_FICTION = "Science-Fiction"
private const val THRILLER = "Thriller"
private const val MYSTERY = "Mystery"
private const val FROM_RATING = 7.8
private const val STRANGERS_RATING = 7.7

internal val PreviewRows = listOf(
    ShowUiModel(
        FROM_ID,
        FROM,
        FROM_YEAR,
        listOf(DRAMA, HORROR, SCIENCE_FICTION),
        FROM_RATING,
        posterUrl = null
    ),
    ShowUiModel(
        STRANGERS_ID,
        STRANGERS,
        STRANGERS_YEAR,
        listOf(DRAMA, THRILLER, MYSTERY),
        STRANGERS_RATING,
        posterUrl = null
    )
)
