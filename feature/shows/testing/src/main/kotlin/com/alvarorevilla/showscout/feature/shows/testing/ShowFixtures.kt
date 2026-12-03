package com.alvarorevilla.showscout.feature.shows.testing

import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private const val DEFAULT_ID = 1
private const val DEFAULT_NAME = "Girls"
private const val DEFAULT_GENRE = "Drama"
private const val DEFAULT_STATUS = "Ended"
private const val DEFAULT_LANGUAGE = "English"
private const val DEFAULT_RUNTIME_MINUTES = 30
private const val DEFAULT_RATING = 6.7
private const val DEFAULT_NETWORK = "HBO"
private const val DEFAULT_SUMMARY = "Lena Dunham's comedy about four twentysomething women."
private val DEFAULT_PREMIERED: LocalDate = LocalDate.of(2012, 4, 15)
private val DEFAULT_ENDED: LocalDate = LocalDate.of(2017, 4, 16)
private val DEFAULT_SCHEDULE = Schedule(days = listOf(DayOfWeek.SUNDAY), time = LocalTime.of(22, 0))

/** A valid [Show] with every field set; override only what the test is about. */
fun aShow(
    id: Int = DEFAULT_ID,
    name: String = DEFAULT_NAME,
    genres: List<String> = listOf(DEFAULT_GENRE),
    premiered: LocalDate? = DEFAULT_PREMIERED,
    ended: LocalDate? = DEFAULT_ENDED,
    rating: Double? = DEFAULT_RATING,
    schedule: Schedule? = DEFAULT_SCHEDULE,
    posterSmallUrl: String? = null,
    posterLargeUrl: String? = null
): Show = Show(
    id = id,
    name = name,
    genres = genres,
    premiered = premiered,
    ended = ended,
    status = DEFAULT_STATUS,
    language = DEFAULT_LANGUAGE,
    runtimeMinutes = DEFAULT_RUNTIME_MINUTES,
    rating = rating,
    network = DEFAULT_NETWORK,
    schedule = schedule,
    officialSite = null,
    imdbId = null,
    posterSmallUrl = posterSmallUrl,
    posterLargeUrl = posterLargeUrl,
    summary = DEFAULT_SUMMARY
)
