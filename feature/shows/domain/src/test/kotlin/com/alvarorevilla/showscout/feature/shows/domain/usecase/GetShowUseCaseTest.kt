package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The detail use case delegates and propagates the Outcome, with mocked repositories: the use case
 * has no rule of its own, so the call itself is what is checked.
 */
class GetShowUseCaseTest {

    private val repository = mockk<ShowRepository>()
    private val getShow = GetShowUseCase(repository)

    @Test
    fun `GIVEN a mocked repository with the show WHEN getting it THEN the show is returned`() =
        runTest {
            // Given
            val show = aShow(id = SHOW_ID)
            coEvery { repository.getById(SHOW_ID) } returns Outcome.Success(show)

            // When
            val result = getShow(SHOW_ID)

            // Then
            assertEquals(Outcome.Success(show), result)
        }

    @Test
    fun `GIVEN a mocked repository WHEN getting a show THEN it is asked once for that id`() =
        runTest {
            // Given
            coEvery { repository.getById(SHOW_ID) } returns Outcome.Success(aShow(id = SHOW_ID))

            // When
            getShow(SHOW_ID)

            // Then
            coVerify(exactly = 1) { repository.getById(SHOW_ID) }
            confirmVerified(repository)
        }

    @Test
    fun `GIVEN a mocked repository failure WHEN getting a show THEN the same failure`() = runTest {
        // Given
        coEvery { repository.getById(SHOW_ID) } returns Outcome.Failure(DataError.NotFound)

        // When
        val result = getShow(SHOW_ID)

        // Then
        assertEquals(Outcome.Failure(DataError.NotFound), result)
    }

    private companion object {
        const val SHOW_ID = 54723
    }
}
