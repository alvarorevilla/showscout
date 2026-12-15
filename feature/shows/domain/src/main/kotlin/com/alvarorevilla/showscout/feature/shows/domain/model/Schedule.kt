package com.alvarorevilla.showscout.feature.shows.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * When a show airs. Typed so presentation renders the days and time in English with the phone's
 * 12/24 h setting ("Sunday · 10:00 PM") instead of re-parsing English text from the API.
 *
 * @param days empty when the source gives no days.
 * @param time `null` when the source gives no time.
 */
public data class Schedule(val days: List<DayOfWeek>, val time: LocalTime?)
