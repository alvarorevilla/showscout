package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

/** Spec A9: the row keeps raw values; the screen formats and translates them. */
class ShowUiModelTest {

    @Test
    fun `GIVEN a show WHEN mapped THEN year, genres as sent, rating and the small poster`() {
        // When
        val row = aShow(
            id = ID,
            name = NAME,
            premiered = PREMIERED,
            genres = listOf(DRAMA, COMEDY),
            rating = RATING,
            posterSmallUrl = SMALL,
            posterLargeUrl = LARGE
        ).toUiModel()

        // Then
        assertEquals(ShowUiModel(ID, NAME, YEAR, listOf(DRAMA, COMEDY), RATING, SMALL), row)
    }

    @Test
    fun `GIVEN no premiere date WHEN mapped THEN no year`() {
        assertNull(aShow(premiered = null).toUiModel().year)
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
        const val YEAR = 2012
        const val RATING = 6.4
        const val SMALL = "https://static.tvmaze.com/small.jpg"
        const val LARGE = "https://static.tvmaze.com/large.jpg"
        val PREMIERED: LocalDate = LocalDate.of(2012, 4, 15)
    }
}
