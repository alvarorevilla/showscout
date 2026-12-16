package com.alvarorevilla.showscout.feature.shows.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

data class Schedule(val days: List<DayOfWeek>, val time: LocalTime?)
