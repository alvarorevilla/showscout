package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.time.LocalDate

private const val YEAR_RANGE = "%d–%d"
private const val OPEN_YEAR_RANGE = "%d–"
private const val IMDB_TITLE_URL = "https://www.imdb.com/title/%s/"

/**
 * Everything the detail shows. Text derived without language rules (years, URLs) is built here;
 * dates, days, time, numbers, genres, status and language stay raw so the UI shows them in the
 * user's language.
 * `null` means "hide this element".
 */
data class ShowDetailUiModel(
    val id: Int,
    val name: String,
    /** The large poster: the detail has room for it. */
    val posterUrl: String?,
    /** "2012–2017", "2012–" while running, "2012" when it ended the same year. */
    val years: String?,
    val rating: Double?,
    val network: String?,
    /** As TVMaze sends them; the screen shows them in the user's language. */
    val genres: List<String>,
    val summary: String?,
    val status: String?,
    val premiered: LocalDate?,
    val ended: LocalDate?,
    val language: String?,
    val runtimeMinutes: Int?,
    val schedule: Schedule?,
    val officialSite: String?,
    val imdbUrl: String?
)

internal fun Show.toDetailUiModel() = ShowDetailUiModel(
    id = id,
    name = name,
    posterUrl = posterLargeUrl,
    years = years(premiered, ended),
    rating = rating,
    network = network,
    genres = genres,
    summary = summary.takeIf { it.isNotBlank() },
    status = status,
    premiered = premiered,
    ended = ended,
    language = language,
    runtimeMinutes = runtimeMinutes,
    schedule = schedule,
    officialSite = officialSite,
    imdbUrl = imdbId?.let { IMDB_TITLE_URL.format(it) }
)

private fun years(premiered: LocalDate?, ended: LocalDate?): String? = when {
    premiered == null -> null
    ended == null -> OPEN_YEAR_RANGE.format(premiered.year)
    ended.year == premiered.year -> premiered.year.toString()
    else -> YEAR_RANGE.format(premiered.year, ended.year)
}
