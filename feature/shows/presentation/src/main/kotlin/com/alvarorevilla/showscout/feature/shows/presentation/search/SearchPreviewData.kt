package com.alvarorevilla.showscout.feature.shows.presentation.search

private const val GIRLS_ID = 139
private const val GILMORE_ID = 525
private const val GIRLS = "Girls"
private const val GILMORE = "Gilmore Girls"
private const val GIRLS_YEAR = 2012
private const val GILMORE_YEAR = 2000
private const val DRAMA = "Drama"
private const val COMEDY = "Comedy"
private const val ROMANCE = "Romance"
private const val GIRLS_RATING = 6.4
private const val GILMORE_RATING = 8.0

/** Sample rows for previews only; screens get real data from the ViewModel. */
internal val PreviewRows = listOf(
    ShowUiModel(
        GIRLS_ID,
        GIRLS,
        GIRLS_YEAR,
        listOf(DRAMA, ROMANCE),
        GIRLS_RATING,
        posterUrl = null
    ),
    ShowUiModel(
        GILMORE_ID,
        GILMORE,
        GILMORE_YEAR,
        listOf(DRAMA, COMEDY, ROMANCE),
        GILMORE_RATING,
        posterUrl = null
    )
)
