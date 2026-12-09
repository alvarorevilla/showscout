package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.presentation.common.LIST_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_SEPARATOR
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

// Formatting in the user's language; the UI model keeps raw values (decision "Numbers in the UI").

/** "Apr 15, 2012" / "15 abr 2012". */
internal fun LocalDate.formatted(locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(this)

/** "Sunday · 10:00 PM" / "domingo · 22:00"; `null` when TVMaze gives neither days nor time. */
internal fun Schedule.formatted(locale: Locale): String? = listOfNotNull(
    days.takeIf {
        it.isNotEmpty()
    }?.joinToString(LIST_SEPARATOR) { it.getDisplayName(TextStyle.FULL, locale) },
    time?.let {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(it)
    }
).takeIf { it.isNotEmpty() }?.joinToString(PART_SEPARATOR)
