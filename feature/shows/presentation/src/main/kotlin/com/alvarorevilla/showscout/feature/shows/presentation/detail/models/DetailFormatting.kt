package com.alvarorevilla.showscout.feature.shows.presentation.detail.models

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.alvarorevilla.showscout.core.designsystem.locale.AppLocale
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.LIST_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.ShowDetailUiModel.Years
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Date
import java.util.concurrent.TimeUnit

// Formatting in `AppLocale`, whatever the phone's language. See decision "Numbers in the UI".

/** "2008–2013", "2015" or "Since 2022", in plain digits whatever the phone's locale. */
@Composable
internal fun yearsText(years: Years): String = when (years) {
    is Years.Range -> "${years.start}$YEAR_DASH${years.end}"
    is Years.Single -> years.year.toString()
    is Years.Since -> stringResource(R.string.detail_years_since, years.year.toString())
}

private val mediumDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(AppLocale)

/** [date] as "Feb 20, 2022". */
internal fun mediumDateText(date: LocalDate): String = mediumDateFormatter.format(date)

/** "Monday, Thursday" and "22:00" (or "10:00 PM" unless [is24Hour], the phone's setting). */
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
 * ICU's best 12/24 h pattern for AppLocale, applied on a UTC day so no time zone shifts the time.
 * See decision "Air time format".
 */
private fun LocalTime.formatted(is24Hour: Boolean): String {
    val skeleton = if (is24Hour) SKELETON_24_HOUR else SKELETON_12_HOUR
    val format = SimpleDateFormat(DateFormat.getBestDateTimePattern(AppLocale, skeleton), AppLocale)
    format.timeZone = TimeZone.GMT_ZONE
    return format.format(Date(TimeUnit.SECONDS.toMillis(toSecondOfDay().toLong())))
}

private const val YEAR_DASH = "–"

private const val SKELETON_24_HOUR = "Hm"
private const val SKELETON_12_HOUR = "hm"
