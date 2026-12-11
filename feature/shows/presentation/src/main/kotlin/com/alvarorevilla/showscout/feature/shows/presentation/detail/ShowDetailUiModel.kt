package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Between the first and the last year: "2022–2026", "2022–" while running. */
private const val YEAR_DASH = "–"
private const val IMDB_TITLE_URL = "https://www.imdb.com/title/%s/"

/**
 * Everything the detail shows. Text that needs no locale is built here: the years from
 * `Int.toString` (Latin digits on any phone; `String.format` would use the phone's locale) and the
 * URLs. Dates, days, time, numbers, genres and status stay raw so the UI formats them (`AppLocale`,
 * the phone's 12/24 h setting, string resources).
 * `null` means "hide this element". Only presentation values: the domain entity stays in the mapper,
 * so a change in the domain model never reaches a composable unseen.
 */
data class ShowDetailUiModel(
    val id: Int,
    val name: String,
    /** The large poster: the detail has room for it. */
    val posterUrl: String?,
    /** "2022–2026", "2022–" while running, "2015" when it ended the same year. */
    val years: String?,
    val rating: Double?,
    val network: String?,
    /** As TVMaze sends them; the screen rewrites only "Science-Fiction" (`genresText`). */
    val genres: List<String>,
    val summary: String?,
    val status: String?,
    val premiered: LocalDate?,
    val ended: LocalDate?,
    val language: String?,
    val runtimeMinutes: Int?,
    /**
     * Air days and time, kept as `java.time` values (the screen names the days in English and
     * follows the 12/24 h setting). Empty and `null` when TVMaze gives no schedule. *Rejected:*
     * the domain `Schedule`, which would tie composables to the domain model.
     */
    val scheduleDays: List<DayOfWeek>,
    val airTime: LocalTime?,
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
    scheduleDays = schedule?.days.orEmpty(),
    airTime = schedule?.time,
    officialSite = officialSite,
    imdbUrl = imdbId?.let { IMDB_TITLE_URL.format(it) }
)

private fun years(premiered: LocalDate?, ended: LocalDate?): String? = when {
    premiered == null -> null
    ended == null -> "${premiered.year}$YEAR_DASH"
    ended.year == premiered.year -> premiered.year.toString()
    else -> "${premiered.year}$YEAR_DASH${ended.year}"
}
