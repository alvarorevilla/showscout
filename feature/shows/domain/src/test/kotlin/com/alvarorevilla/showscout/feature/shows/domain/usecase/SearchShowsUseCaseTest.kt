package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.FROM_QUERY
import com.alvarorevilla.showscout.feature.shows.testing.aSearchQuery
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The search delegates and propagates; the text rules are `SearchQuery`'s, tested there. */
class SearchShowsUseCaseTest {

    private val repository = mockk<ShowRepository>()
    private val searchShows = SearchShowsUseCase(repository)
    private val query = aSearchQuery(FROM_QUERY)

    @Test
    fun `GIVEN the repository returns shows WHEN searching THEN returned, asked once`() = runTest {
        // Given
        val shows = listOf(aShow())
        coEvery { repository.search(query) } returns Outcome.Success(shows)

        // When
        val result = searchShows(query)

        // Then
        assertEquals(Outcome.Success(shows), result)
        coVerify(exactly = 1) { repository.search(query) }
        confirmVerified(repository)
    }

    @Test
    fun `GIVEN a repository failure WHEN searching THEN the same failure, not retried`() = runTest {
        // Given
        coEvery { repository.search(query) } returns Outcome.Failure(DataError.Network)

        // When
        val result = searchShows(query)

        // Then
        assertEquals(Outcome.Failure(DataError.Network), result)
        coVerify(exactly = 1) { repository.search(query) }
        confirmVerified(repository)
    }

    @Test
    fun `GIVEN the search is canceled WHEN invoked THEN the cancellation propagates`() = runTest {
        // Given: cancellation (a newer query) reaches the use case from the repository
        coEvery { repository.search(query) } throws CancellationException(CANCELED)

        // When
        val thrown = assertFailsWith<CancellationException> { searchShows(query) }

        // Then: never swallowed into a Failure (use cases do not catch), and not retried
        assertEquals(CANCELED, thrown.message)
        coVerify(exactly = 1) { repository.search(query) }
        confirmVerified(repository)
    }

    private companion object {
        const val CANCELED = "superseded by a newer query"
    }
}
