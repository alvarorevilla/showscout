package com.alvarorevilla.showscout.feature.shows.presentation.detail

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.text.format.DateFormat
import com.alvarorevilla.showscout.feature.shows.presentation.common.LIST_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_SEPARATOR
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// Formatting in the user's language; the UI model keeps raw values (decision "Numbers in the UI").

/** "Feb 20, 2022" / "20 feb 2022". */
internal fun LocalDate.formatted(locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(this)

/**
 * "Sunday · 10:00 PM" / "domingo · 22:00"; `null` when TVMaze gives neither days nor time. The time
 * follows the phone's 12/24 h setting ([is24Hour], from `DateFormat.is24HourFormat`), passed in so
 * both are testable.
 */
internal fun formattedSchedule(
    days: List<DayOfWeek>,
    time: LocalTime?,
    locale: Locale,
    is24Hour: Boolean
): String? = listOfNotNull(
    days.takeIf { dayList -> dayList.isNotEmpty() }
        ?.joinToString(LIST_SEPARATOR) { day -> day.getDisplayName(TextStyle.FULL, locale) },
    time?.formatted(locale, is24Hour)
).takeIf { parts -> parts.isNotEmpty() }?.joinToString(PART_SEPARATOR)

/**
 * The locale's hour and minute order and separators, with the hour cycle the user chose. Formatted by
 * ICU, which generated the pattern and so understands every letter in it (day periods included);
 * the time is placed on a UTC day so no time zone shifts it.
 */
private fun LocalTime.formatted(locale: Locale, is24Hour: Boolean): String {
    val skeleton = if (is24Hour) SKELETON_24_HOUR else SKELETON_12_HOUR
    val format = SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    format.timeZone = TimeZone.GMT_ZONE
    return format.format(Date(TimeUnit.SECONDS.toMillis(toSecondOfDay().toLong())))
}

/** ICU skeletons: hour (24 h or 12 h with its day period) and minutes. */
private const val SKELETON_24_HOUR = "Hm"
private const val SKELETON_12_HOUR = "hm"
