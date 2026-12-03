package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

/** Spec A6: what the mapper derives; dates, days and numbers stay raw for the UI to format. */
class ShowDetailUiModelTest {

    @Test
    fun `GIVEN an ended show WHEN mapped THEN start and end years`() {
        assertEquals(
            ENDED_YEARS,
            aShow(premiered = PREMIERED, ended = ENDED).toDetailUiModel().years
        )
    }

    @Test
    fun `GIVEN a running show WHEN mapped THEN an open range`() {
        assertEquals(
            RUNNING_YEARS,
            aShow(premiered = PREMIERED, ended = null).toDetailUiModel().years
        )
    }

    @Test
    fun `GIVEN a show that ended the year it started WHEN mapped THEN one year`() {
        assertEquals(
            SAME_YEAR,
            aShow(premiered = PREMIERED, ended = SAME_YEAR_END).toDetailUiModel().years
        )
    }

    @Test
    fun `GIVEN no premiere WHEN mapped THEN no years`() {
        assertNull(aShow(premiered = null, ended = ENDED).toDetailUiModel().years)
    }

    @Test
    fun `GIVEN genres WHEN mapped THEN kept as sent, for the screen to translate`() {
        assertEquals(
            listOf(DRAMA, ROMANCE),
            aShow(genres = listOf(DRAMA, ROMANCE)).toDetailUiModel().genres
        )
    }

    @Test
    fun `GIVEN an IMDb id WHEN mapped THEN its title URL, and no link without one`() {
        assertEquals(IMDB_URL, aShow(imdbId = IMDB_ID).toDetailUiModel().imdbUrl)
        assertNull(aShow(imdbId = null).toDetailUiModel().imdbUrl)
    }

    @Test
    fun `GIVEN a blank summary WHEN mapped THEN no summary section`() {
        assertNull(aShow(summary = BLANK).toDetailUiModel().summary)
    }

    @Test
    fun `GIVEN a full show WHEN mapped THEN the large poster and raw values`() {
        // When
        val detail = aShow(
            id = ID,
            posterSmallUrl = SMALL,
            posterLargeUrl = LARGE,
            premiered = PREMIERED,
            ended = ENDED
        ).toDetailUiModel()

        // Then
        assertEquals(ID, detail.id)
        assertEquals(LARGE, detail.posterUrl)
        assertEquals(PREMIERED, detail.premiered)
        assertEquals(ENDED, detail.ended)
    }

    private companion object {
        const val ID = 139
        const val ENDED_YEARS = "2012–2017"
        const val RUNNING_YEARS = "2012–"
        const val SAME_YEAR = "2012"
        const val DRAMA = "Drama"
        const val ROMANCE = "Romance"
        const val IMDB_ID = "tt1723816"
        const val IMDB_URL = "https://www.imdb.com/title/tt1723816/"
        const val BLANK = "  "
        const val SMALL = "https://static.tvmaze.com/small.jpg"
        const val LARGE = "https://static.tvmaze.com/large.jpg"
        val PREMIERED: LocalDate = LocalDate.of(2012, 4, 15)
        val ENDED: LocalDate = LocalDate.of(2017, 4, 16)
        val SAME_YEAR_END: LocalDate = LocalDate.of(2012, 12, 1)
    }
}
