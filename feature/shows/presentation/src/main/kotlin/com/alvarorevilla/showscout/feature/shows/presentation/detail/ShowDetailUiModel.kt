package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.annotation.StringRes
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.model.ShowStatus
import com.alvarorevilla.showscout.feature.shows.presentation.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Everything the detail shows. The URLs come ready from the domain. Years, dates, days, time,
 * numbers and genres stay raw, and the status is a string resource or TVMaze's text, so the UI
 * formats them (`AppLocale`, the phone's 12/24 h setting, string resources). `null` means "hide
 * this element". Only presentation values: the domain entity stays in the mapper, so a change in
 * the domain model never reaches a composable unseen.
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
    val status: StatusText?,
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

    /**
     * The status row's text: a string resource for a status the app knows, TVMaze's own text for
     * any other. *Rejected:* the domain `ShowStatus` here, which would tie composables to the
     * domain model.
     */
    sealed interface StatusText {
        data class Resource(@StringRes val id: Int) : StatusText

        /** A status the app does not know, shown as TVMaze wrote it. */
        data class Received(val text: String) : StatusText
    }
}

internal fun Show.toDetailUiModel() = ShowDetailUiModel(
    name = name,
    posterUrl = posterLargeUrl,
    years = years(premiered, ended, isRunning = isRunning),
    rating = rating,
    network = network,
    genres = genres,
    summary = summary.takeIf { it.isNotBlank() },
    status = status?.toStatusText(),
    premiered = premiered,
    ended = ended,
    language = language,
    runtimeMinutes = runtimeMinutes,
    scheduleDays = schedule?.days.orEmpty(),
    airTime = schedule?.time,
    officialSite = officialSite,
    imdbUrl = imdbUrl
)

/** Exhaustive: a status the domain adds does not compile until it has a text. */
private fun ShowStatus.toStatusText(): ShowDetailUiModel.StatusText = when (this) {
    ShowStatus.Running -> ShowDetailUiModel.StatusText.Resource(R.string.status_running)

    ShowStatus.Ended -> ShowDetailUiModel.StatusText.Resource(R.string.status_ended)

    ShowStatus.ToBeDetermined ->
        ShowDetailUiModel.StatusText.Resource(R.string.status_to_be_determined)

    ShowStatus.InDevelopment ->
        ShowDetailUiModel.StatusText.Resource(R.string.status_in_development)

    is ShowStatus.Other -> ShowDetailUiModel.StatusText.Received(raw)
}

private fun years(
    premiered: LocalDate?,
    ended: LocalDate?,
    isRunning: Boolean
): ShowDetailUiModel.Years? = when {
    premiered == null -> null
    ended == null && isRunning -> ShowDetailUiModel.Years.Since(premiered.year)
    ended == null || ended.year == premiered.year -> ShowDetailUiModel.Years.Single(premiered.year)
    else -> ShowDetailUiModel.Years.Range(premiered.year, ended.year)
}
