package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The start screen's ranking of the TVMaze index, with a fake and with a MockK mock. */
class GetHighlyRatedShowsUseCaseTest {

    private val repository = FakeShowRepository()
    private val getHighlyRated = GetHighlyRatedShowsUseCase(repository)

    @Test
    fun `GIVEN the index WHEN ranking THEN highest rating first, ties in index order`() = runTest {
        // Given
        repository.indexResult = Outcome.Success(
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
        repository.indexResult =
            Outcome.Success(
                listOf(aShow(id = FIRST_ID, rating = null), aShow(id = SECOND_ID, rating = LOW))
            )

        // When
        val shows = highlyRated()

        // Then
        assertEquals(listOf(SECOND_ID), shows.map(Show::id))
    }

    @Test
    fun `GIVEN more shows than the limit WHEN ranking THEN only the best 50`() = runTest {
        // Given: ratings 1.0, 1.1, … so the best are the last ones of the index
        val index = (1..MAX_SHOWS + EXTRA).map { id -> aShow(id = id, rating = 1 + id / TENTHS) }
        repository.indexResult = Outcome.Success(index)

        // When
        val shows = highlyRated()

        // Then
        assertEquals(MAX_SHOWS, shows.size)
        assertEquals((MAX_SHOWS + EXTRA downTo EXTRA + 1).toList(), shows.map(Show::id))
    }

    @Test
    fun `GIVEN a repository failure WHEN ranking THEN the same failure`() = runTest {
        // Given
        repository.indexResult = Outcome.Failure(DataError.Network)

        // When
        val result = getHighlyRated(Unit)

        // Then
        assertEquals(Outcome.Failure(DataError.Network), result)
        assertEquals(1, repository.indexRequestCount)
    }

    @Test
    fun `GIVEN a mocked repository WHEN ranking THEN the index is asked for once`() = runTest {
        // Given
        val mockedRepository = mockk<ShowRepository>()
        coEvery { mockedRepository.getIndex() } returns
            Outcome.Success(listOf(aShow(id = FIRST_ID, rating = HIGH)))

        // When
        val result = GetHighlyRatedShowsUseCase(mockedRepository)(Unit)

        // Then
        assertEquals(
            listOf(FIRST_ID),
            assertIs<Outcome.Success<List<Show>>>(result).value.map(Show::id)
        )
        coVerify(exactly = 1) { mockedRepository.getIndex() }
        confirmVerified(mockedRepository)
    }

    @Test
    fun `GIVEN a mocked repository failure WHEN ranking THEN the same failure is returned`() =
        runTest {
            // Given
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.getIndex() } returns Outcome.Failure(DataError.Network)

            // When
            val result = GetHighlyRatedShowsUseCase(mockedRepository)(Unit)

            // Then
            assertEquals(Outcome.Failure(DataError.Network), result)
            coVerify(exactly = 1) { mockedRepository.getIndex() }
            confirmVerified(mockedRepository)
        }

    private suspend fun highlyRated(): List<Show> =
        assertIs<Outcome.Success<List<Show>>>(getHighlyRated(Unit)).value

    private companion object {
        const val FIRST_ID = 1
        const val SECOND_ID = 2
        const val THIRD_ID = 3
        const val FOURTH_ID = 4
        const val LOW = 6.0
        const val HIGH = 8.0
        const val TOP = 9.2

        /** The production limit, written out: changing it must fail this test. */
        const val MAX_SHOWS = 50
        const val EXTRA = 10
        const val TENTHS = 10.0
    }
}
