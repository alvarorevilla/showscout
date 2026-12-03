package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

/**
 * Spec A9: the row is pre-formatted; missing parts are omitted, never shown as empty separators.
 */
class ShowUiModelTest {

    @Test
    fun `GIVEN year and genres WHEN mapped THEN subtitle is year then genres`() {
        // When
        val row = aShow(premiered = PREMIERED, genres = listOf(DRAMA, COMEDY)).toUiModel()

        // Then
        assertEquals(FULL_SUBTITLE, row.subtitle)
    }

    @Test
    fun `GIVEN no premiere date WHEN mapped THEN only the genres`() {
        assertEquals(
            GENRES_ONLY,
            aShow(premiered = null, genres = listOf(DRAMA, COMEDY)).toUiModel().subtitle
        )
    }

    @Test
    fun `GIVEN no genres WHEN mapped THEN only the year`() {
        assertEquals(
            YEAR_ONLY,
            aShow(premiered = PREMIERED, genres = emptyList()).toUiModel().subtitle
        )
    }

    @Test
    fun `GIVEN neither WHEN mapped THEN no subtitle`() {
        assertNull(aShow(premiered = null, genres = emptyList()).toUiModel().subtitle)
    }

    @Test
    fun `GIVEN a rating and a poster WHEN mapped THEN the rating value and the small poster`() {
        // When
        val row = aShow(id = ID, name = NAME, rating = RATING, posterSmallUrl = POSTER).toUiModel()

        // Then
        assertEquals(ShowUiModel(ID, NAME, FULL_SUBTITLE_DEFAULT, RATING, POSTER), row)
    }

    @Test
    fun `GIVEN no rating WHEN mapped THEN no rating element`() {
        assertNull(aShow(rating = null).toUiModel().rating)
    }

    private companion object {
        const val ID = 139
        const val NAME = "Girls"
        const val DRAMA = "Drama"
        const val COMEDY = "Comedy"
        const val FULL_SUBTITLE = "2012 · Drama, Comedy"
        const val FULL_SUBTITLE_DEFAULT = "2012 · Drama"
        const val GENRES_ONLY = "Drama, Comedy"
        const val YEAR_ONLY = "2012"
        const val RATING = 6.4
        const val POSTER = "https://static.tvmaze.com/uploads/images/medium_portrait/31/78286.jpg"
        val PREMIERED: LocalDate = LocalDate.of(2012, 4, 15)
    }
}
