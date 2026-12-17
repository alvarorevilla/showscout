package com.alvarorevilla.showscout.feature.shows.presentation.detail.models

import androidx.annotation.StringRes
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.model.ShowStatus
import com.alvarorevilla.showscout.feature.shows.presentation.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Everything the detail shows, as raw presentation values the UI formats; a `null` hides its
 * element. No domain type, so a domain change never reaches a composable unseen.
 */
internal data class ShowDetailUiModel(
    val name: String,
    val posterUrl: String?,
    val years: Years?,
    val rating: Double?,
    val network: String?,
    val genres: List<String>,
    val summary: String?,
    val status: StatusText?,
    val premiered: LocalDate?,
    val ended: LocalDate?,
    val language: String?,
    val runtimeMinutes: Int?,
    val scheduleDays: List<DayOfWeek>,
    val airTime: LocalTime?,
    val officialSite: String?,
    val imdbUrl: String?
) {
    /** The header's years; `yearsText` writes them. See decision "Years of a running show". */
    sealed interface Years {
        /** "2008–2013". */
        data class Range(val start: Int, val end: Int) : Years

        /** Ended the year it started, or no end date while not running. */
        data class Single(val year: Int) : Years

        data class Since(val year: Int) : Years
    }

    sealed interface StatusText {
        data class Resource(@StringRes val id: Int) : StatusText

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
