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

/** Schemes a link may open: a web page. */
private const val HTTP_SCHEME = "http://"
private const val HTTPS_SCHEME = "https://"
private val webSchemes = listOf(HTTP_SCHEME, HTTPS_SCHEME)

/** An IMDb title id: `tt` and digits, the only shape the IMDb link is built from. */
private const val IMDB_TITLE_ID_PATTERN = "^tt\\d+$"
private val imdbTitleId = Regex(IMDB_TITLE_ID_PATTERN)

/** The title page of a validated IMDb id. */
private const val IMDB_TITLE_PREFIX = "https://www.imdb.com/title/"
private const val IMDB_TITLE_SUFFIX = "/"

/**
 * TVMaze's rating scale. A value outside it is a broken record, not a rating: it becomes "no
 * rating" instead of a star with a negative or eleven-out-of-ten score. NaN is outside it too:
 * `NetworkJson` rejects it in a response, and a `Double` built in code that holds it fails every
 * comparison. *Rejected:* clamping, which would show an invented 0 or 10.
 */
private const val MIN_RATING = 0.0
private const val MAX_RATING = 10.0
private val ratingRange = MIN_RATING..MAX_RATING

/** TVMaze's spellings of the statuses the app knows; any other is kept as received. */
private const val STATUS_RUNNING = "Running"
private const val STATUS_ENDED = "Ended"
private const val STATUS_TO_BE_DETERMINED = "To Be Determined"
private const val STATUS_IN_DEVELOPMENT = "In Development"

/**
 * Turns a wire show into a domain [Show], or `null` when it cannot be used: without an `id` it
 * cannot be opened, without a name it cannot be shown. Callers drop `null`s from lists.
 * Everything else is cleaned here, once: HTML stripped, `webChannel` fallback, typed dates,
 * blank or invalid values turned into `null` instead of reaching the UI as an empty row or a
 * broken link (an official site only if http(s), an IMDb id only if `tt` and digits, and then
 * its link is built here, next to that check), a rating only within 0–10. The status becomes a
 * [ShowStatus].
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

/**
 * Whether [url] is an http(s) address. The link hands it to whatever app claims its scheme, so a
 * `javascript:`, `file:` or `intent:` value from the API never reaches it. *Rejected:* `Uri.parse`,
 * which accepts any scheme and would still need this check.
 */
private fun isWebAddress(url: String): Boolean =
    webSchemes.any { scheme -> url.startsWith(scheme, ignoreCase = true) }

/**
 * TVMaze's exact spelling; another case of a known word is [ShowStatus.Other], shown as
 * received.
 */
private fun String.toShowStatus(): ShowStatus = when (this) {
    STATUS_RUNNING -> ShowStatus.Running
    STATUS_ENDED -> ShowStatus.Ended
    STATUS_TO_BE_DETERMINED -> ShowStatus.ToBeDetermined
    STATUS_IN_DEVELOPMENT -> ShowStatus.InDevelopment
    else -> ShowStatus.Other(this)
}

/** Only ever called with an id that matched [imdbTitleId], so the URL cannot be bent. */
private fun imdbTitleUrl(id: String): String = IMDB_TITLE_PREFIX + id + IMDB_TITLE_SUFFIX

/** Unknown day names are dropped; an empty time means "not given". */
private fun ScheduleDto.toDomain() = Schedule(
    days = days.orEmpty().mapNotNull { day -> day?.toDayOfWeekOrNull() },
    time = time.toLocalTimeOrNull()
)

/**
 * HTML → plain text with every entity decoded (`&amp;`, `&eacute;`…), using AndroidX's
 * `HtmlCompat` (official, no extra library) instead of a hand-written regex, which misses entities.
 */
private fun String.stripHtml(): String =
    HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()

/** The API may send a blank string for a missing value: like `null`, it means "not given". */
private fun String?.nonBlank(): String? = this?.takeIf { text -> text.isNotBlank() }

// Parsing helpers: an invalid value from the API becomes null, it never throws. Only the parse
// exception is caught, so a real bug still surfaces.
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
