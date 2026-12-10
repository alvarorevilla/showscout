package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A5: the detail use case delegates and propagates the Outcome (fake and MockK mock). */
class GetShowUseCaseTest {

    private val repository = FakeShowRepository()
    private val getShow = GetShowUseCase(repository)

    @Test
    fun `GIVEN a show WHEN getting it by id THEN the repository is asked for that id and the show returned`() =
        runTest {
            // Given
            val show = aShow(id = SHOW_ID)
            repository.detailResult = Outcome.Success(show)

            // When
            val result = getShow(SHOW_ID)

            // Then
            assertEquals(listOf(SHOW_ID), repository.requestedIds)
            assertEquals(Outcome.Success(show), result)
        }

    @Test
    fun `GIVEN a removed show WHEN getting it THEN NotFound is returned unchanged`() = runTest {
        // Given
        repository.detailResult = Outcome.Failure(DataError.NotFound)

        // When
        val result = getShow(SHOW_ID)

        // Then
        assertEquals(Outcome.Failure(DataError.NotFound), result)
    }

    @Test
    fun `GIVEN a mocked repository WHEN getting a show THEN it is asked once for that id`() =
        runTest {
            // Given
            val show = aShow(id = SHOW_ID)
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.getById(SHOW_ID) } returns Outcome.Success(show)

            // When
            val result = GetShowUseCase(mockedRepository)(SHOW_ID)

            // Then
            assertEquals(Outcome.Success(show), result)
            coVerify(exactly = 1) { mockedRepository.getById(SHOW_ID) }
            confirmVerified(mockedRepository)
        }

    @Test
    fun `GIVEN a mocked repository failure WHEN getting a show THEN the same failure is returned`() =
        runTest {
            // Given
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.getById(SHOW_ID) } returns Outcome.Failure(DataError.Network)

            // When
            val result = GetShowUseCase(mockedRepository)(SHOW_ID)

            // Then
            assertEquals(Outcome.Failure(DataError.Network), result)
            coVerify(exactly = 1) { mockedRepository.getById(SHOW_ID) }
            confirmVerified(mockedRepository)
        }

    private companion object {
        const val SHOW_ID = 54723
    }
}
