package com.alvarorevilla.showscout.feature.shows.data.mapper

import androidx.core.text.HtmlCompat
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ScheduleDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ShowDto
import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.model.ShowStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

private const val HTTP_SCHEME = "http://"
private const val HTTPS_SCHEME = "https://"
private val webSchemes = listOf(HTTP_SCHEME, HTTPS_SCHEME)

private const val IMDB_TITLE_ID_PATTERN = "^tt\\d+$"
private val imdbTitleId = Regex(IMDB_TITLE_ID_PATTERN)

private const val IMDB_TITLE_PREFIX = "https://www.imdb.com/title/"
private const val IMDB_TITLE_SUFFIX = "/"

/** A rating outside TVMaze's scale, NaN included, is "no rating". See decision "Rating range". */
private const val MIN_RATING = 0.0
private const val MAX_RATING = 10.0
private val ratingRange = MIN_RATING..MAX_RATING

private const val STATUS_RUNNING = "Running"
private const val STATUS_ENDED = "Ended"
private const val STATUS_TO_BE_DETERMINED = "To Be Determined"
private const val STATUS_IN_DEVELOPMENT = "In Development"

/**
 * A domain [Show], or `null` without an id or a name. Cleans everything once: a blank or invalid
 * value becomes `null` instead of an empty row or a broken link.
 */
internal fun ShowDto.toDomain(): Show? {
    val validName = name.nonBlank()
    if (id == null || validName == null) return null
    return Show(
        id = id,
        name = validName,
        genres = genres.orEmpty().mapNotNull { genre -> genre.nonBlank() },
        premiered = premiered.toLocalDateOrNull(),
        ended = ended.toLocalDateOrNull(),
        status = status.nonBlank()?.toShowStatus(),
        language = language.nonBlank(),
        runtimeMinutes = runtime ?: averageRuntime,
        rating = rating?.average?.takeIf { average -> average in ratingRange },
        network = network?.name.nonBlank() ?: webChannel?.name.nonBlank(),
        schedule = schedule?.toDomain(),
        officialSite = officialSite.nonBlank()?.takeIf(::isWebAddress),
        imdbUrl = externals?.imdb.nonBlank()?.takeIf(imdbTitleId::matches)?.let(::imdbTitleUrl),
        posterSmallUrl = image?.medium.nonBlank(),
        posterLargeUrl = image?.original.nonBlank(),
        summary = summary?.stripHtml().orEmpty()
    )
}

/** Only http(s): a link opens whatever app claims its scheme. See decision "Link validation". */
private fun isWebAddress(url: String): Boolean =
    webSchemes.any { scheme -> url.startsWith(scheme, ignoreCase = true) }

/** TVMaze's exact spelling; anything else is [ShowStatus.Other]. */
private fun String.toShowStatus(): ShowStatus = when (this) {
    STATUS_RUNNING -> ShowStatus.Running
    STATUS_ENDED -> ShowStatus.Ended
    STATUS_TO_BE_DETERMINED -> ShowStatus.ToBeDetermined
    STATUS_IN_DEVELOPMENT -> ShowStatus.InDevelopment
    else -> ShowStatus.Other(this)
}

private fun imdbTitleUrl(id: String): String = IMDB_TITLE_PREFIX + id + IMDB_TITLE_SUFFIX

private fun ScheduleDto.toDomain() = Schedule(
    days = days.orEmpty().mapNotNull { day -> day?.toDayOfWeekOrNull() },
    time = time.toLocalTimeOrNull()
)

/** Decodes every entity (`&amp;`, `&eacute;`). See decision "HTML in summaries". */
private fun String.stripHtml(): String =
    HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()

/** A blank string from the API means "not given", like `null`. */
private fun String?.nonBlank(): String? = this?.takeIf { text -> text.isNotBlank() }

// Only the parse exception is caught, so a real bug still surfaces.
private fun String?.toLocalDateOrNull(): LocalDate? = nonBlank()?.let { text ->
    try {
        LocalDate.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun String?.toLocalTimeOrNull(): LocalTime? = nonBlank()?.let { text ->
    try {
        LocalTime.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun String.toDayOfWeekOrNull(): DayOfWeek? =
    DayOfWeek.entries.firstOrNull { day -> day.name.equals(this, ignoreCase = true) }
