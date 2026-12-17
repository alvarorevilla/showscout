package com.alvarorevilla.showscout.feature.shows.presentation.detail.screens.preview

import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.ShowDetailUiModel
import java.time.DayOfWeek
import java.time.LocalDate

private const val PREMIERED = "2022-02-20"
private const val NAME = "FROM"
private const val PREMIERE_YEAR = 2022
private const val RATING = 7.8
private const val NETWORK = "MGM+"
private const val DRAMA = "Drama"
private const val HORROR = "Horror"
private const val SCIENCE_FICTION = "Science-Fiction"
private const val SUMMARY =
    "FROM unravels the mystery of a nightmarish town that traps all those who enter."
private const val LANGUAGE = "English"
private const val RUNTIME = 51
private const val SITE = "https://www.mgmplus.com/series/from"
private const val IMDB = "https://www.imdb.com/title/tt9813792/"

/** The real FROM for previews: still running, with no air time from TVMaze. */
internal val PreviewShow = ShowDetailUiModel(
    name = NAME,
    posterUrl = null,
    years = ShowDetailUiModel.Years.Since(PREMIERE_YEAR),
    rating = RATING,
    network = NETWORK,
    genres = listOf(DRAMA, HORROR, SCIENCE_FICTION),
    summary = SUMMARY,
    status = ShowDetailUiModel.StatusText.Resource(R.string.status_running),
    premiered = LocalDate.parse(PREMIERED),
    ended = null,
    language = LANGUAGE,
    runtimeMinutes = RUNTIME,
    scheduleDays = listOf(DayOfWeek.SUNDAY),
    airTime = null,
    officialSite = SITE,
    imdbUrl = IMDB
)
