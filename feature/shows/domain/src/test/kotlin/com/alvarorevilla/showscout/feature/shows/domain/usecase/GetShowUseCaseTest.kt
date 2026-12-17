package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.FROM_ID
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The detail use case delegates and propagates the Outcome. */
class GetShowUseCaseTest {

    private val repository = mockk<ShowRepository>()
    private val getShow = GetShowUseCase(repository)

    @Test
    fun `GIVEN a show WHEN getting it by id THEN returned, asked once for that id`() = runTest {
        // Given
        val show = aShow(id = FROM_ID)
        coEvery { repository.getById(FROM_ID) } returns Outcome.Success(show)

        // When
        val result = getShow(FROM_ID)

        // Then
        assertEquals(Outcome.Success(show), result)
        coVerify(exactly = 1) { repository.getById(FROM_ID) }
        confirmVerified(repository)
    }

    @Test
    fun `GIVEN a removed show WHEN getting it THEN NotFound unchanged, not retried`() = runTest {
        // Given
        coEvery { repository.getById(FROM_ID) } returns Outcome.Failure(DataError.NotFound)

        // When
        val result = getShow(FROM_ID)

        // Then
        assertEquals(Outcome.Failure(DataError.NotFound), result)
        coVerify(exactly = 1) { repository.getById(FROM_ID) }
        confirmVerified(repository)
    }
}
