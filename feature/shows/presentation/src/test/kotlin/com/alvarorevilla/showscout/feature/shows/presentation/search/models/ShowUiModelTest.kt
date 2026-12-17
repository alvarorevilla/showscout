package com.alvarorevilla.showscout.feature.shows.presentation.search.models

import com.alvarorevilla.showscout.feature.shows.testing.FROM_ID
import com.alvarorevilla.showscout.feature.shows.testing.FROM_NAME
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

/** The row keeps raw values; the screen formats them. */
class ShowUiModelTest {

    @Test
    fun `GIVEN a show WHEN mapped THEN year, genres as sent, rating and the small poster`() {
        // When
        val row = aShow(
            id = FROM_ID,
            name = FROM_NAME,
            premiered = PREMIERED,
            genres = listOf(FIRST_GENRE, SECOND_GENRE),
            rating = RATING,
            posterSmallUrl = SMALL,
            posterLargeUrl = LARGE
        ).toUiModel()

        // Then
        val genres = listOf(FIRST_GENRE, SECOND_GENRE)
        assertEquals(ShowUiModel(FROM_ID, FROM_NAME, YEAR, genres, RATING, SMALL), row)
    }

    @Test
    fun `GIVEN no premiere date WHEN mapped THEN no year`() {
        // When
        val row = aShow(premiered = null).toUiModel()

        // Then
        assertNull(row.year)
    }

    @Test
    fun `GIVEN no rating WHEN mapped THEN no rating element`() {
        // When
        val row = aShow(rating = null).toUiModel()

        // Then
        assertNull(row.rating)
    }

    private companion object {
        const val FIRST_GENRE = "Drama"
        const val SECOND_GENRE = "Horror"
        const val YEAR = 2022
        const val RATING = 7.8
        const val SMALL = "https://static.tvmaze.com/small.jpg"
        const val LARGE = "https://static.tvmaze.com/large.jpg"
        val PREMIERED: LocalDate = LocalDate.of(2022, 2, 20)
    }
}
