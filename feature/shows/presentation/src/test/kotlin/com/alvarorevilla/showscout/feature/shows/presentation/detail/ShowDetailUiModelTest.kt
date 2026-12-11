package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/**
 * What the mapper derives; dates, days and numbers stay raw for the UI to format. Dates of Colin
 * From Accounts (TVMaze 64860), a "from" result that has ended.
 */
class ShowDetailUiModelTest {

    @Test
    fun `GIVEN an ended show WHEN mapped THEN start and end years`() {
        // When
        val detail = aShow(premiered = PREMIERED, ended = ENDED).toDetailUiModel()

        // Then
        assertEquals(ENDED_YEARS, detail.years)
    }

    @Test
    fun `GIVEN a running show WHEN mapped THEN an open range`() {
        // When
        val detail = aShow(premiered = PREMIERED, ended = null).toDetailUiModel()

        // Then
        assertEquals(RUNNING_YEARS, detail.years)
    }

    @Test
    fun `GIVEN a show that ended the year it started WHEN mapped THEN one year`() {
        // When
        val detail = aShow(premiered = PREMIERED, ended = SAME_YEAR_END).toDetailUiModel()

        // Then
        assertEquals(SAME_YEAR, detail.years)
    }

    @Test
    fun `GIVEN no premiere WHEN mapped THEN no years`() {
        // When
        val detail = aShow(premiered = null, ended = ENDED).toDetailUiModel()

        // Then
        assertNull(detail.years)
    }

    @Test
    fun `GIVEN genres WHEN mapped THEN kept as received`() {
        // When
        val detail = aShow(genres = listOf(COMEDY, ROMANCE)).toDetailUiModel()

        // Then
        assertEquals(listOf(COMEDY, ROMANCE), detail.genres)
    }

    @Test
    fun `GIVEN an IMDb id WHEN mapped THEN its title URL`() {
        // When
        val detail = aShow(imdbId = IMDB_ID).toDetailUiModel()

        // Then
        assertEquals(IMDB_URL, detail.imdbUrl)
    }

    @Test
    fun `GIVEN no IMDb id WHEN mapped THEN no link`() {
        // When
        val detail = aShow(imdbId = null).toDetailUiModel()

        // Then
        assertNull(detail.imdbUrl)
    }

    @Test
    fun `GIVEN a blank summary WHEN mapped THEN no summary section`() {
        // When
        val detail = aShow(summary = BLANK).toDetailUiModel()

        // Then
        assertNull(detail.summary)
    }

    @Test
    fun `GIVEN a full show WHEN mapped THEN the large poster and raw values`() {
        // When
        val detail = aShow(
            posterSmallUrl = SMALL,
            posterLargeUrl = LARGE,
            premiered = PREMIERED,
            ended = ENDED
        ).toDetailUiModel()

        // Then
        assertEquals(LARGE, detail.posterUrl)
        assertEquals(PREMIERED, detail.premiered)
        assertEquals(ENDED, detail.ended)
    }

    @Test
    fun `GIVEN a show with a schedule WHEN mapped THEN its days and air time`() {
        // When
        val detail = aShow(schedule = Schedule(AIR_DAYS, AIR_TIME)).toDetailUiModel()

        // Then: presentation values, formatted by the screen with `AppLocale`
        assertEquals(AIR_DAYS, detail.scheduleDays)
        assertEquals(AIR_TIME, detail.airTime)
    }

    @Test
    fun `GIVEN no schedule WHEN mapped THEN no days and no time`() {
        // When
        val detail = aShow(schedule = null).toDetailUiModel()

        // Then
        assertTrue(detail.scheduleDays.isEmpty())
        assertNull(detail.airTime)
    }

    private companion object {
        const val ENDED_YEARS = "2022–2026"
        const val RUNNING_YEARS = "2022–"
        const val SAME_YEAR = "2022"
        const val COMEDY = "Comedy"
        const val ROMANCE = "Romance"
        const val IMDB_ID = "tt18228732"
        const val IMDB_URL = "https://www.imdb.com/title/tt18228732/"
        const val BLANK = "  "
        const val SMALL = "https://static.tvmaze.com/small.jpg"
        const val LARGE = "https://static.tvmaze.com/large.jpg"
        val PREMIERED: LocalDate = LocalDate.of(2022, 12, 1)
        val ENDED: LocalDate = LocalDate.of(2026, 9, 7)
        val SAME_YEAR_END: LocalDate = LocalDate.of(2022, 12, 31)
        val AIR_DAYS = listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val AIR_TIME: LocalTime = LocalTime.of(21, 0)
    }
}
