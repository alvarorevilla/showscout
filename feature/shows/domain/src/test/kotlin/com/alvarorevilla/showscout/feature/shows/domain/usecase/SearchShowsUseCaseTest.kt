package com.alvarorevilla.showscout.feature.shows.domain.usecase

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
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

/**
 * The search operation, with a fake and with a MockK mock of the repository. The rules on the text
 * (normalization, limits) are `SearchQuery`'s and tested there: a query reaching the use case is
 * already one worth a request.
 */
class SearchShowsUseCaseTest {

    private val repository = FakeShowRepository()
    private val searchShows = SearchShowsUseCase(repository)

    @Test
    fun `GIVEN the repository returns shows WHEN searching THEN they are returned`() = runTest {
        // Given
        val shows = listOf(aShow())
        repository.defaultSearchResult = Outcome.Success(shows)

        // When
        val result = searchShows(aSearchQuery(QUERY))

        // Then
        assertEquals(Outcome.Success(shows), result)
    }

    @Test
    fun `GIVEN a parsed padded query WHEN searching THEN the repository receives it normalized`() =
        runTest {
            // When
            searchShows(aSearchQuery(SPACED_QUERY))

            // Then
            assertEquals(listOf(NORMALIZED_QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a repository failure WHEN searching THEN the same failure is returned`() = runTest {
        // Given
        repository.defaultSearchResult = Outcome.Failure(DataError.Network)

        // When
        val result = searchShows(aSearchQuery(QUERY))

        // Then
        assertEquals(Outcome.Failure(DataError.Network), result)
    }

    @Test
    fun `GIVEN a valid query WHEN invoked THEN the mock is called once with that query`() =
        runTest {
            // Given
            val query = aSearchQuery(PADDED_QUERY)
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.search(query) } returns Outcome.Success(emptyList())

            // When
            SearchShowsUseCase(mockedRepository)(query)

            // Then
            coVerify(exactly = 1) { mockedRepository.search(aSearchQuery(QUERY)) }
            confirmVerified(mockedRepository)
        }

    @Test
    fun `GIVEN the search is cancelled WHEN invoked THEN the cancellation propagates`() = runTest {
        // Given: cancellation (a newer query) reaches the use case from the repository
        val query = aSearchQuery(QUERY)
        val mockedRepository = mockk<ShowRepository>()
        coEvery { mockedRepository.search(query) } throws CancellationException(CANCELLED)

        // When
        val thrown = assertFailsWith<CancellationException> {
            SearchShowsUseCase(mockedRepository)(query)
        }

        // Then: never swallowed into a Failure (use cases do not catch), and not retried
        assertEquals(CANCELLED, thrown.message)
        coVerify(exactly = 1) { mockedRepository.search(query) }
        confirmVerified(mockedRepository)
    }

    private companion object {
        const val SPACED_QUERY = "  the   office "
        const val NORMALIZED_QUERY = "the office"
        const val QUERY = "from"
        const val PADDED_QUERY = "  from  "
        const val CANCELLED = "superseded by a newer query"
    }
}
