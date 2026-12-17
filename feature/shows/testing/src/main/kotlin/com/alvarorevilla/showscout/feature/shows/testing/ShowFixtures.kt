package com.alvarorevilla.showscout.feature.shows.testing

import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.model.ShowStatus
import java.time.DayOfWeek
import java.time.LocalDate

/** The sample show the tests tell about: TVMaze's FROM, searched as "from". */
const val FROM_ID = 54723
const val FROM_NAME = "FROM"
const val FROM_QUERY = "from"

private const val DEFAULT_ID = 1
private const val DEFAULT_GENRE = "Drama"
private const val DEFAULT_LANGUAGE = "English"
private const val DEFAULT_RUNTIME_MINUTES = 51
private const val DEFAULT_RATING = 7.8
private const val DEFAULT_NETWORK = "MGM+"
private const val DEFAULT_SUMMARY =
    "FROM unravels the mystery of a nightmarish town that traps all those who enter."
private val defaultPremiered: LocalDate = LocalDate.of(2022, 2, 20)
private const val NOT_A_VALID_QUERY = "Not a valid search query: "
private val defaultSchedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = null)

/** A valid [Show] from FROM's real data (running, no air time); override what the test is about. */
fun aShow(
    id: Int = DEFAULT_ID,
    name: String = FROM_NAME,
    genres: List<String> = listOf(DEFAULT_GENRE),
    premiered: LocalDate? = defaultPremiered,
    ended: LocalDate? = null,
    rating: Double? = DEFAULT_RATING,
    schedule: Schedule? = defaultSchedule,
    posterSmallUrl: String? = null,
    posterLargeUrl: String? = null,
    status: ShowStatus? = ShowStatus.Running,
    language: String? = DEFAULT_LANGUAGE,
    runtimeMinutes: Int? = DEFAULT_RUNTIME_MINUTES,
    network: String? = DEFAULT_NETWORK,
    officialSite: String? = null,
    imdbUrl: String? = null,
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
    imdbUrl = imdbUrl,
    posterSmallUrl = posterSmallUrl,
    posterLargeUrl = posterLargeUrl,
    summary = summary
)

/** [text] parsed as the search field is; fails the test if it is not a query worth a request. */
fun aSearchQuery(text: String): SearchQuery {
    val parsed = SearchQuery.parse(text)
    return checkNotNull((parsed as? SearchQuery.Parsed.Valid)?.query) { NOT_A_VALID_QUERY + text }
}
