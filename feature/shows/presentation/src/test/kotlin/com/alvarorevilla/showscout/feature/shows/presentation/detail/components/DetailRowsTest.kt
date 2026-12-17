package com.alvarorevilla.showscout.feature.shows.presentation.detail.components

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.ShowDetailUiModel
import com.alvarorevilla.showscout.feature.shows.testing.FROM_NAME
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Which detail rows a show has, in order, decided without composition (ICU needs Robolectric). */
@RunWith(AndroidJUnit4::class)
class DetailRowsTest {

    @Test
    fun `GIVEN every value WHEN the rows are built THEN all six, in order`() {
        // When
        val rows = detailRows(FULL, is24Hour = true)

        // Then
        assertEquals(
            listOf(
                DetailRowData(R.string.detail_status, DetailValue.Resource(STATUS_RES)),
                DetailRowData(R.string.detail_premiered, DetailValue.Parts(listOf(PREMIERED_EN))),
                DetailRowData(R.string.detail_ended, DetailValue.Parts(listOf(ENDED_EN))),
                DetailRowData(R.string.detail_language, DetailValue.Parts(listOf(LANGUAGE))),
                DetailRowData(R.string.detail_runtime, DetailValue.Minutes(RUNTIME)),
                DetailRowData(
                    R.string.detail_schedule,
                    DetailValue.Parts(listOf(DAY_EN, TIME_24_EN))
                )
            ),
            rows
        )
    }

    @Test
    fun `GIVEN no values WHEN the rows are built THEN none`() {
        // When
        val rows = detailRows(EMPTY, is24Hour = true)

        // Then
        assertEquals(emptyList(), rows)
    }

    @Test
    fun `GIVEN a status the app does not know WHEN the rows are built THEN it as received`() {
        // When
        val rows = detailRows(
            EMPTY.copy(status = ShowDetailUiModel.StatusText.Received(OTHER)),
            is24Hour = true
        )

        // Then
        assertEquals(
            listOf(DetailRowData(R.string.detail_status, DetailValue.Parts(listOf(OTHER)))),
            rows
        )
    }

    @Test
    fun `GIVEN the phone on 12 h WHEN the rows are built THEN the air time in 12 h`() {
        // When
        val rows = detailRows(EMPTY.copy(airTime = AIR_TIME), is24Hour = false)

        // Then
        val row = rows.single()
        assertEquals(R.string.detail_schedule, row.label)
        val time = assertIs<DetailValue.Parts>(row.value).parts.single()
        assertTrue(time.endsWith(DAY_PERIOD_EN), time)
    }

    private companion object {
        const val LANGUAGE = "English"
        const val OTHER = "Pilot"
        const val RUNTIME = 60
        const val PREMIERED_EN = "Feb 20, 2022"
        const val ENDED_EN = "Mar 1, 2024"
        const val DAY_EN = "Sunday"
        const val TIME_24_EN = "22:00"
        const val DAY_PERIOD_EN = "PM"
        const val YEAR = 2022
        const val PREMIERED_MONTH = 2
        const val PREMIERED_DAY = 20
        const val ENDED_YEAR = 2024
        const val ENDED_MONTH = 3
        const val ENDED_DAY = 1
        const val HOUR = 22
        val STATUS_RES = R.string.status_running
        val AIR_TIME: LocalTime = LocalTime.of(HOUR, 0)
        val EMPTY = ShowDetailUiModel(
            name = FROM_NAME,
            posterUrl = null,
            years = null,
            rating = null,
            network = null,
            genres = emptyList(),
            summary = null,
            status = null,
            premiered = null,
            ended = null,
            language = null,
            runtimeMinutes = null,
            scheduleDays = emptyList(),
            airTime = null,
            officialSite = null,
            imdbUrl = null
        )
        val FULL = EMPTY.copy(
            status = ShowDetailUiModel.StatusText.Resource(STATUS_RES),
            premiered = LocalDate.of(YEAR, PREMIERED_MONTH, PREMIERED_DAY),
            ended = LocalDate.of(ENDED_YEAR, ENDED_MONTH, ENDED_DAY),
            language = LANGUAGE,
            runtimeMinutes = RUNTIME,
            scheduleDays = listOf(DayOfWeek.SUNDAY),
            airTime = AIR_TIME
        )
    }
}
