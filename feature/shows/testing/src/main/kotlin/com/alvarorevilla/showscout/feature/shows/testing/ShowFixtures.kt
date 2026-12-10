package com.alvarorevilla.showscout.feature.shows.testing

import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.time.DayOfWeek
import java.time.LocalDate

private const val DEFAULT_ID = 1
private const val DEFAULT_NAME = "FROM"
private const val DEFAULT_GENRE = "Drama"
private const val DEFAULT_STATUS = "Running"
private const val DEFAULT_LANGUAGE = "English"
private const val DEFAULT_RUNTIME_MINUTES = 51
private const val DEFAULT_RATING = 7.8
private const val DEFAULT_NETWORK = "MGM+"
private const val DEFAULT_SUMMARY =
    "FROM unravels the mystery of a nightmarish town that traps all those who enter."
private val DEFAULT_PREMIERED: LocalDate = LocalDate.of(2022, 2, 20)
private val DEFAULT_SCHEDULE = Schedule(days = listOf(DayOfWeek.SUNDAY), time = null)

/**
 * A valid [Show] based on the real data of FROM (TVMaze 54723); override only what the test is about.
 * Like the real show it is still running (no end date) and TVMaze gives no air time.
 */
fun aShow(
    id: Int = DEFAULT_ID,
    name: String = DEFAULT_NAME,
    genres: List<String> = listOf(DEFAULT_GENRE),
    premiered: LocalDate? = DEFAULT_PREMIERED,
    ended: LocalDate? = null,
    rating: Double? = DEFAULT_RATING,
    schedule: Schedule? = DEFAULT_SCHEDULE,
    posterSmallUrl: String? = null,
    posterLargeUrl: String? = null,
    status: String? = DEFAULT_STATUS,
    language: String? = DEFAULT_LANGUAGE,
    runtimeMinutes: Int? = DEFAULT_RUNTIME_MINUTES,
    network: String? = DEFAULT_NETWORK,
    officialSite: String? = null,
    imdbId: String? = null,
    summary: String = DEFAULT_SUMMARY
): Show = Show(
    id = id,
    name = name,
    genres = genres,
    premiered = premiered,
    ended = ended,
    status = status,
    language = language,
    runtimeMinutes = runtimeMinutes,
    rating = rating,
    network = network,
    schedule = schedule,
    officialSite = officialSite,
    imdbId = imdbId,
    posterSmallUrl = posterSmallUrl,
    posterLargeUrl = posterLargeUrl,
    summary = summary
)
