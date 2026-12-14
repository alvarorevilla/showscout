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
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The search business rule, with a fake and with a MockK mock of the repository. */
class SearchShowsUseCaseTest {

    private val repository = FakeShowRepository()
    private val searchShows = SearchShowsUseCase(repository)

    @Test
    fun `GIVEN the repository returns shows WHEN searching THEN they are returned`() = runTest {
        // Given
        val shows = listOf(aShow())
        repository.searchResult = Outcome.Success(shows)

        // When
        val result = searchShows(QUERY)

        // Then
        assertEquals(Outcome.Success(shows), result)
    }

    @Test
    fun `GIVEN an empty query WHEN searching THEN empty success without calling the repository`() =
        assertNotSearched(EMPTY_QUERY)

    @Test
    fun `GIVEN a blank query WHEN searching THEN empty success without calling the repository`() =
        assertNotSearched(BLANK_QUERY)

    @Test
    fun `GIVEN a one-character query WHEN searching THEN empty success, no repository call`() =
        assertNotSearched(ONE_CHARACTER_QUERY)

    @Test
    fun `GIVEN a padded two-character query WHEN searching THEN it is searched`() = runTest {
        // When
        searchShows(PADDED_TWO_CHARACTER_QUERY)

        // Then
        assertEquals(listOf(TWO_CHARACTER_QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN repeated inner spaces WHEN searching THEN one space, trimmed`() = runTest {
        // When
        searchShows(SPACED_QUERY)

        // Then: one normalization, so "the  office" and "the office" share a cache entry
        assertEquals(listOf(NORMALIZED_QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN Unicode spaces between words WHEN searching THEN one ASCII space`() = runTest {
        // When: a no-break space and an ideographic space, as pasted text can carry
        searchShows(UNICODE_SPACED_QUERY)

        // Then: the same search as typed with plain spaces
        assertEquals(listOf(NORMALIZED_QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN a long query cut on a space WHEN searched THEN no trailing space is sent`() =
        runTest {
            // When: the 100th character after normalizing is a space
            searchShows(LETTER.repeat(CUT_AT_SPACE) + SPACE_THEN_MORE)

            // Then
            assertEquals(listOf(LETTER.repeat(CUT_AT_SPACE)), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a repository failure WHEN searching THEN the same failure is returned`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)

        // When
        val result = searchShows(QUERY)

        // Then
        assertEquals(Outcome.Failure(DataError.Network), result)
    }

    @Test
    fun `GIVEN a padded valid query WHEN invoked THEN the mock is called once, trimmed`() =
        runTest {
            // Given
            val mockedRepository = mockk<ShowRepository>()
            coEvery { mockedRepository.search(QUERY) } returns Outcome.Success(emptyList())

            // When
            SearchShowsUseCase(mockedRepository)(PADDED_QUERY)

            // Then
            coVerify(exactly = 1) { mockedRepository.search(QUERY) }
            confirmVerified(mockedRepository)
        }

    @Test
    fun `GIVEN a 101-character query WHEN searched THEN the repository receives the first 100`() =
        runTest {
            // When
            searchShows(LETTER.repeat(EXPECTED_MAX + 1))

            // Then: the use case bounds the request itself, not only the search field
            assertEquals(listOf(LETTER.repeat(EXPECTED_MAX)), repository.searchedQueries)
        }

    @Test
    fun `GIVEN the search is cancelled WHEN invoked THEN the cancellation propagates`() = runTest {
        // Given: cancellation (a newer query) reaches the use case from the repository
        val mockedRepository = mockk<ShowRepository>()
        coEvery { mockedRepository.search(QUERY) } throws CancellationException(CANCELLED)

        // When
        val thrown = assertFailsWith<CancellationException> {
            SearchShowsUseCase(mockedRepository)(QUERY)
        }

        // Then: never swallowed into a Failure (use cases do not catch)
        assertEquals(CANCELLED, thrown.message)
    }

    @Test
    fun `GIVEN 101 characters WHEN capped THEN 100, the search limit`() {
        // When
        val capped = SearchShowsUseCase.cap(LETTER.repeat(EXPECTED_MAX + 1))

        // Then
        assertEquals(LETTER.repeat(EXPECTED_MAX), capped)
    }

    @Test
    fun `GIVEN padding that pushes a query over the limit WHEN searched THEN normalized first`() =
        runTest {
            // When: 100 letters after leading spaces; the spaces must not take room from them
            searchShows(BLANK_QUERY + LETTER.repeat(EXPECTED_MAX))

            // Then
            assertEquals(listOf(LETTER.repeat(EXPECTED_MAX)), repository.searchedQueries)
        }

    @Test
    fun `GIVEN the search limit WHEN read THEN 100 characters`() {
        // Then: pinned here, so changing it is a visible change of behaviour
        assertEquals(EXPECTED_MAX, SearchShowsUseCase.MAX_QUERY_LENGTH)
    }

    @Test
    fun `GIVEN an emoji across the limit WHEN capped THEN dropped whole, never cut in half`() {
        // Given: 99 letters + an emoji of two chars = 101 chars
        val query = LETTER.repeat(EXPECTED_MAX - 1) + EMOJI

        // When
        val capped = SearchShowsUseCase.cap(query)

        // Then
        assertEquals(LETTER.repeat(EXPECTED_MAX - 1), capped)
    }

    @Test
    fun `GIVEN a query within the limit WHEN capped THEN unchanged`() {
        // When
        val capped = SearchShowsUseCase.cap(QUERY)

        // Then
        assertEquals(QUERY, capped)
    }

    private fun assertNotSearched(query: String) = runTest {
        // Given
        repository.searchResult = Outcome.Success(listOf(aShow()))

        // When
        val result = searchShows(query)

        // Then
        assertEquals(Outcome.Success(emptyList()), result)
        assertTrue(repository.searchedQueries.isEmpty())
    }

    private companion object {
        const val CUT_AT_SPACE = 99
        const val SPACE_THEN_MORE = " more"
        const val SPACED_QUERY = "  the   office "
        const val NORMALIZED_QUERY = "the office"
        const val UNICODE_SPACED_QUERY = "the\u00A0\u3000office"
        const val EXPECTED_MAX = 100
        const val LETTER = "a"
        const val EMOJI = "\uD83D\uDE00"
        const val QUERY = "from"
        const val PADDED_QUERY = "  from  "
        const val EMPTY_QUERY = ""
        const val BLANK_QUERY = "   "
        const val ONE_CHARACTER_QUERY = " f "
        const val TWO_CHARACTER_QUERY = "fr"
        const val PADDED_TWO_CHARACTER_QUERY = " fr "
        const val CANCELLED = "superseded by a newer query"
    }
}
