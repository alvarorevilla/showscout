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

/**
 * The detail use case delegates and propagates the Outcome. The behavior runs on the fake; the
 * MockK mock only verifies the call (once, that id, nothing else).
 */
class GetShowUseCaseTest {

    private val repository = FakeShowRepository()
    private val getShow = GetShowUseCase(repository)

    @Test
    fun `GIVEN a show WHEN getting it by id THEN the show is returned`() = runTest {
        // Given
        val show = aShow(id = SHOW_ID)
        repository.detailResult = Outcome.Success(show)

        // When
        val result = getShow(SHOW_ID)

        // Then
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
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.getById(SHOW_ID) } returns
                Outcome.Success(aShow(id = SHOW_ID))

            // When
            GetShowUseCase(mockedRepository)(SHOW_ID)

            // Then
            coVerify(exactly = 1) { mockedRepository.getById(SHOW_ID) }
            confirmVerified(mockedRepository)
        }

    @Test
    fun `GIVEN a mocked repository failure WHEN getting a show THEN it is asked once`() =
        runTest {
            // Given
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.getById(SHOW_ID) } returns
                Outcome.Failure(DataError.Network)

            // When
            GetShowUseCase(mockedRepository)(SHOW_ID)

            // Then: a failure is not retried inside the use case
            coVerify(exactly = 1) { mockedRepository.getById(SHOW_ID) }
            confirmVerified(mockedRepository)
        }

    private companion object {
        const val SHOW_ID = 54723
    }
}
