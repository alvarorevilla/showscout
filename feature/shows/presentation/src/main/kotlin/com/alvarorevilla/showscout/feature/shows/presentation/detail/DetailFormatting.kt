package com.alvarorevilla.showscout.feature.shows.presentation.detail

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.alvarorevilla.showscout.core.designsystem.locale.AppLocale
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.LIST_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.detail.ShowDetailUiModel.Years
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Date
import java.util.concurrent.TimeUnit

// Formatting in [AppLocale], whatever the phone's language; the UI model keeps raw values, so
// what is shown and what is tested come from one place.

/**
 * "2008–2013", "2015" or "Since 2022", the same text for TalkBack. The years are plain digits
 * (`Int.toString`), never formatted with the phone's locale, which could give non-Latin digits.
 */
@Composable
internal fun yearsText(years: Years): String = when (years) {
    is Years.Range -> "${years.start}$YEAR_DASH${years.end}"
    is Years.Single -> years.year.toString()
    is Years.Since -> stringResource(R.string.detail_years_since, years.year.toString())
}

/** "Feb 20, 2022". Immutable and thread-safe, so built once instead of per date. */
private val mediumDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(AppLocale)

/**
 * [date] as "Feb 20, 2022". A function, not a `LocalDate` extension: the format is the detail's,
 * not something every date in the module should offer.
 */
internal fun mediumDateText(date: LocalDate): String = mediumDateFormatter.format(date)

/**
 * The schedule's parts: the days ("Monday, Thursday") and the time ("10:00 PM" / "22:00"), shown as
 * "Monday, Thursday · 22:00"; empty when TVMaze gives neither. The time follows the phone's 12/24 h
 * setting ([is24Hour], from `DateFormat.is24HourFormat`), a user setting rather than a language,
 * passed in so both cycles are testable.
 */
internal fun scheduleParts(
    days: List<DayOfWeek>,
    time: LocalTime?,
    is24Hour: Boolean
): List<String> = listOfNotNull(
    days.takeIf { dayList -> dayList.isNotEmpty() }
        ?.joinToString(LIST_SEPARATOR) { day -> day.getDisplayName(TextStyle.FULL, AppLocale) },
    time?.formatted(is24Hour)
)

/**
 * [AppLocale]'s hour and minute order and separators, with the hour cycle the user chose. Formatted
 * by ICU, which generated the pattern and so understands every letter in it (day periods included);
 * the time is placed on a UTC day so no time zone shifts it.
 */
private fun LocalTime.formatted(is24Hour: Boolean): String {
    val skeleton = if (is24Hour) SKELETON_24_HOUR else SKELETON_12_HOUR
    val format = SimpleDateFormat(DateFormat.getBestDateTimePattern(AppLocale, skeleton), AppLocale)
    format.timeZone = TimeZone.GMT_ZONE
    return format.format(Date(TimeUnit.SECONDS.toMillis(toSecondOfDay().toLong())))
}

/** Between the first and the last year: "2008–2013". */
private const val YEAR_DASH = "–"

/** ICU skeletons: hour (24 h or 12 h with its day period) and minutes. */
private const val SKELETON_24_HOUR = "Hm"
private const val SKELETON_12_HOUR = "hm"
