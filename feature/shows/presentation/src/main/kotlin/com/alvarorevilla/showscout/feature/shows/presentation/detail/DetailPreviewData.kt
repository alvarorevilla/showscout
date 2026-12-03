package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private const val ID = 139
private const val PREMIERED = "2012-04-15"
private const val ENDED = "2017-04-16"
private const val AIR_TIME = "22:00"
private const val NAME = "Girls"
private const val YEARS = "2012–2017"
private const val RATING = 6.4
private const val NETWORK = "HBO"
private const val DRAMA = "Drama"
private const val ROMANCE = "Romance"
private const val SUMMARY = "A comic look at the humiliations and triumphs of girls in their 20s."
private const val STATUS = "Ended"
private const val LANGUAGE = "English"
private const val RUNTIME = 30
private const val SITE = "https://www.hbo.com/girls"
private const val IMDB = "https://www.imdb.com/title/tt1723816/"

/** A complete show for previews only; screens get real data from the ViewModel. */
internal val PreviewShow = ShowDetailUiModel(
    id = ID,
    name = NAME,
    posterUrl = null,
    years = YEARS,
    rating = RATING,
    network = NETWORK,
    genres = listOf(DRAMA, ROMANCE),
    summary = SUMMARY,
    status = STATUS,
    premiered = LocalDate.parse(PREMIERED),
    ended = LocalDate.parse(ENDED),
    language = LANGUAGE,
    runtimeMinutes = RUNTIME,
    schedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = LocalTime.parse(AIR_TIME)),
    officialSite = SITE,
    imdbUrl = IMDB
)
