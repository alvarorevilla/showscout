package com.alvarorevilla.showscout.feature.shows.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * When a show airs. Typed so presentation renders the days and time in the user's language
 * ("domingos · 22:00") instead of re-parsing English text from the API.
 *
 * @param days empty when the source gives no days.
 * @param time `null` when the source gives no time.
 */
data class Schedule(val days: List<DayOfWeek>, val time: LocalTime?)
