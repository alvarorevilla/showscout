package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.usecase.invoke
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The start screen's ranking of the TVMaze index, asked for once. */
class GetHighlyRatedShowsUseCaseTest {

    private val repository = mockk<ShowRepository>()
    private val getHighlyRated = GetHighlyRatedShowsUseCase(repository)

    @Test
    fun `GIVEN the index WHEN ranking THEN highest rating first, ties in index order`() = runTest {
        // Given
        givenIndex(
            listOf(
                aShow(id = FIRST_ID, rating = LOW),
                aShow(id = SECOND_ID, rating = HIGH),
                aShow(id = THIRD_ID, rating = LOW),
                aShow(id = FOURTH_ID, rating = TOP)
            )
        )

        // When
        val shows = highlyRated()

        // Then
        assertEquals(listOf(FOURTH_ID, SECOND_ID, FIRST_ID, THIRD_ID), shows.map(Show::id))
    }

    @Test
    fun `GIVEN shows without a rating WHEN ranking THEN they are left out`() = runTest {
        // Given
        givenIndex(
            listOf(aShow(id = FIRST_ID, rating = null), aShow(id = SECOND_ID, rating = LOW))
        )

        // When
        val shows = highlyRated()

        // Then
        assertEquals(listOf(SECOND_ID), shows.map(Show::id))
    }

    @Test
    fun `GIVEN a show rated 0 WHEN ranking THEN it is kept, last`() = runTest {
        // Given: 0 is a rating, unlike a missing one
        givenIndex(listOf(aShow(id = FIRST_ID, rating = LOWEST_RATING), aShow(id = SECOND_ID)))

        // When
        val shows = highlyRated()

        // Then
        assertEquals(listOf(SECOND_ID, FIRST_ID), shows.map(Show::id))
    }

    @Test
    fun `GIVEN more shows than the limit WHEN ranking THEN only the best 50`() = runTest {
        // Given: ratings 1.0, 1.1, … so the best are the last ones of the index
        val index = (1..MAX_SHOWS + EXTRA).map { id -> aShow(id = id, rating = 1 + id / TENTHS) }
        givenIndex(index)

        // When
        val shows = highlyRated()

        // Then
        assertEquals(MAX_SHOWS, shows.size)
        assertEquals((MAX_SHOWS + EXTRA downTo EXTRA + 1).toList(), shows.map(Show::id))
    }

    @Test
    fun `GIVEN a repository failure WHEN ranking THEN the same failure, not retried`() = runTest {
        // Given
        coEvery { repository.getIndex() } returns Outcome.Failure(DataError.Network)

        // When
        val result = getHighlyRated()

        // Then
        assertEquals(Outcome.Failure(DataError.Network), result)
        coVerify(exactly = 1) { repository.getIndex() }
        confirmVerified(repository)
    }

    private fun givenIndex(index: List<Show>) {
        coEvery { repository.getIndex() } returns Outcome.Success(index)
    }

    /** The ranked shows; the index is asked for once and nothing else is called. */
    private suspend fun highlyRated(): List<Show> {
        val shows = assertIs<Outcome.Success<List<Show>>>(getHighlyRated()).value
        coVerify(exactly = 1) { repository.getIndex() }
        confirmVerified(repository)
        return shows
    }

    private companion object {
        const val FIRST_ID = 1
        const val SECOND_ID = 2
        const val THIRD_ID = 3
        const val FOURTH_ID = 4
        const val LOWEST_RATING = 0.0
        const val LOW = 6.0
        const val HIGH = 8.0
        const val TOP = 9.2

        /** The production limit, written out: changing it must fail this test. */
        const val MAX_SHOWS = 50
        const val EXTRA = 10
        const val TENTHS = 10.0
    }
}
