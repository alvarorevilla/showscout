package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** TVMaze's status of a show still airing; any other status, or none, is not running. */
private const val STATUS_RUNNING = "Running"
private const val IMDB_TITLE_URL = "https://www.imdb.com/title/%s/"

/**
 * Everything the detail shows. Text that needs no locale is built here: the URLs. Years, dates,
 * days, time, numbers, genres and status stay raw so the UI formats them (`AppLocale`, the phone's
 * 12/24 h setting, string resources). `null` means "hide this element". Only
 * presentation values: the domain entity stays in the mapper, so a change in the domain model never
 * reaches a composable unseen.
 */
internal data class ShowDetailUiModel(
    val name: String,
    /** The large poster: the detail has room for it. */
    val posterUrl: String?,
    /** Which years the header shows (`yearsText`); `null` without a premiere. */
    val years: Years?,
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
) {
    /**
     * The header's years as numbers; the screen writes them ("Since" is English text, so it comes
     * from a string resource). *Rejected:* "2022–" for a show without an end date: TalkBack reads
     * the bare dash aloud, and TVMaze also leaves the end empty for shows that are not running.
     */
    sealed interface Years {
        /** "2008–2013". */
        data class Range(val start: Int, val end: Int) : Years

        /** "2015": ended the year it started, or no end date while not running. */
        data class Single(val year: Int) : Years

        /** "Since 2022": running. */
        data class Since(val year: Int) : Years
    }
}

internal fun Show.toDetailUiModel() = ShowDetailUiModel(
    name = name,
    posterUrl = posterLargeUrl,
    years = years(premiered, ended, running = status == STATUS_RUNNING),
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

private fun years(
    premiered: LocalDate?,
    ended: LocalDate?,
    running: Boolean
): ShowDetailUiModel.Years? = when {
    premiered == null -> null
    ended == null && running -> ShowDetailUiModel.Years.Since(premiered.year)
    ended == null || ended.year == premiered.year -> ShowDetailUiModel.Years.Single(premiered.year)
    else -> ShowDetailUiModel.Years.Range(premiered.year, ended.year)
}
