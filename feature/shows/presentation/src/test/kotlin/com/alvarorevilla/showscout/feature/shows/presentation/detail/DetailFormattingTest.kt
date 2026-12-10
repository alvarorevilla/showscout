package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Spec #86 A7: the air time follows the phone's 12/24 h setting; #103: day names and time in
 * English whatever the phone's language. Robolectric, because the pattern comes from Android's ICU
 * data. A 12 h time may hold a narrow no-break space
 * before the day period, so it is checked by its parts.
 */
@RunWith(AndroidJUnit4::class)
class DetailFormattingTest {

    private val airTime: LocalTime = LocalTime.of(AIR_HOUR, 0)

    @Test
    fun `GIVEN a 24 h phone in English WHEN the air time is formatted THEN 21_00`() {
        // When
        val text = formattedSchedule(NO_DAYS, airTime, is24Hour = true)

        // Then
        assertEquals(TIME_24, text)
    }

    @Test
    fun `GIVEN a 12 h phone in English WHEN the air time is formatted THEN 9_00 PM`() {
        // When
        val text = assertNotNull(formattedSchedule(NO_DAYS, airTime, is24Hour = false))

        // Then
        assertTrue(text.startsWith(TIME_12), text)
        assertTrue(text.endsWith(PM), text)
    }

    @Test
    fun `GIVEN days and a time WHEN the schedule is formatted THEN English day names and the time`() {
        // When
        val text = formattedSchedule(DAYS, airTime, is24Hour = true)

        // Then
        assertEquals(SCHEDULE_24, text)
    }

    private companion object {
        const val AIR_HOUR = 21
        val NO_DAYS = emptyList<DayOfWeek>()
        const val TIME_24 = "21:00"
        const val TIME_12 = "9:00"
        const val PM = "PM"
        val DAYS = listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        const val SCHEDULE_24 = "Monday, Thursday · 21:00"
    }
}
