package com.alvarorevilla.showscout.feature.shows.presentation.detail.preview

import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.ShowDetailUiModel
import java.time.DayOfWeek
import java.time.LocalDate

/** The real FROM for previews: still running, with no air time from TVMaze. */
internal val PreviewShow = ShowDetailUiModel(
    name = "FROM",
    posterUrl = null,
    years = ShowDetailUiModel.Years.Since(year = 2022),
    rating = 7.8,
    network = "MGM+",
    genres = listOf("Drama", "Horror", "Science-Fiction"),
    summary = "FROM unravels the mystery of a nightmarish town that traps all those who enter.",
    status = ShowDetailUiModel.StatusText.Resource(R.string.status_running),
    premiered = LocalDate.parse("2022-02-20"),
    ended = null,
    language = "English",
    runtimeMinutes = 51,
    scheduleDays = listOf(DayOfWeek.SUNDAY),
    airTime = null,
    officialSite = "https://www.mgmplus.com/series/from",
    imdbUrl = "https://www.imdb.com/title/tt9813792/"
)
