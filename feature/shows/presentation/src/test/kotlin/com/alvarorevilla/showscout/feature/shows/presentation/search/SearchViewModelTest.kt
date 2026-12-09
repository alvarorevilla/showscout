package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.presentation.LOADING_DELAY_MS
import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetTopRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Spec A1–A8: the search pipeline with virtual time. The repository is a fake with per-query
 * results and delays, so cancellation and timing are observable without real waits.
 */
class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeShowRepository()
    private val networkMonitor = TestNetworkMonitor(online = true)
    private val imagePreloader = FakeImagePreloader()
    private lateinit var viewModel: SearchViewModel

    /**
     * After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel = createViewModel(SavedStateHandle())
    }

    private fun createViewModel(handle: SavedStateHandle) = SearchViewModel(
        handle,
        SearchShowsUseCase(repository),
        GetTopRatedShowsUseCase(repository),
        networkMonitor,
        imagePreloader
    )

    private val state get() = viewModel.state.value
    private val content get() = state.content

    /** Starts the pipeline (it begins on first observation) and records every content. */
    private fun TestScope.subscribe(): List<SearchContent> {
        val contents = mutableListOf<SearchContent>()
        backgroundScope.launch { viewModel.state.collect { contents += it.content } }
        // Runs the collector now: the pipeline is listening before the test sends events, as it is
        // on screen (a keyboard Search sent with nobody listening would be dropped).
        runCurrent()
        return contents
    }

    private fun type(query: String) = viewModel.onEvent(SearchEvent.QueryChanged(query))

    @Test
    fun `GIVEN fast typing WHEN the debounce elapses THEN only the last query runs`() = runTest {
        // Given
        subscribe()
        type(PARTIAL_QUERY)
        advanceTimeBy(TYPING_GAP_MS)

        // When
        type(QUERY)
        advanceTimeBy(DEBOUNCE_MS - 1)
        runCurrent()
        val beforeDebounce = repository.searchedQueries.toList()
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), beforeDebounce)
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN typing WHEN a key is pressed THEN the field updates at once`() = runTest {
        // Given
        subscribe()

        // When
        type(QUERY)
        runCurrent()

        // Then
        assertEquals(QUERY, state.query)
    }

    @Test
    fun `GIVEN a slow search WHEN a newer query arrives THEN only newer results`() = runTest {
        // Given
        repository.searchDelayMs = mapOf(QUERY to SLOW_MS)
        repository.searchResults = mapOf(
            QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME))),
            NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
        )
        val contents = subscribe()
        type(QUERY)
        advanceTimeBy(DEBOUNCE_MS + LOADING_DELAY_MS + 1)

        // When
        type(NEWER_QUERY)
        advanceUntilIdle()

        // Then: the old search started, was cancelled, and its result never reached the screen
        assertEquals(listOf(QUERY, NEWER_QUERY), repository.searchedQueries)
        assertEquals(NEWER_SHOW_NAME, assertIs<SearchContent.Success>(content).shows.single().name)
        val successes = contents.filterIsInstance<SearchContent.Success>()
        val shownNames = successes.map { it.shows.single().name }
        assertTrue(SHOW_NAME !in shownNames)
    }

    @Test
    fun `GIVEN a blank query WHEN searched THEN the top-rated list and no search`() = runTest {
        // Given
        repository.searchResult = Outcome.Success(listOf(aShow()))
        repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        type(BLANK_QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(
            listOf(SECOND_ID),
            assertIs<SearchContent.TopRated>(content).shows.map {
                it.id
            }
        )
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN one character WHEN searched THEN TooShort and no request`() = runTest {
        // Given
        subscribe()

        // When
        type(ONE_CHARACTER)
        advanceUntilIdle()

        // Then
        assertEquals(SearchContent.TooShort, content)
        assertEquals(emptyList(), repository.searchedQueries)
    }

    @Test
    fun `GIVEN no results WHEN searched THEN Empty`() = runTest {
        // Given
        repository.searchResult = Outcome.Success(emptyList())
        subscribe()

        // When
        type(NO_RESULTS_QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(SearchContent.Empty(NO_RESULTS_QUERY), content)
    }

    @Test
    fun `GIVEN a failure WHEN searched THEN Error with its message and recovery`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        subscribe()

        // When
        type(QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(SearchContent.Error(DataError.Server(SERVER_ERROR).toErrorUi()), content)
    }

    @Test
    fun `GIVEN results WHEN searched THEN Success with rows in order`() = runTest {
        // Given
        val shows = listOf(aShow(id = FIRST_ID), aShow(id = SECOND_ID))
        repository.searchResult = Outcome.Success(shows)
        subscribe()

        // When
        type(QUERY)
        advanceUntilIdle()

        // Then
        val ids = assertIs<SearchContent.Success>(content).shows.map { it.id }
        assertEquals(listOf(FIRST_ID, SECOND_ID), ids)
    }

    @Test
    fun `GIVEN a fast answer WHEN searched THEN Loading is never shown`() = runTest {
        // Given
        repository.searchDelayMs = mapOf(QUERY to FAST_MS)
        repository.searchResult = Outcome.Success(listOf(aShow()))
        val contents = subscribe()
        val beforeTyping = contents.size

        // When
        type(QUERY)
        advanceUntilIdle()

        // Then
        assertFalse(SearchContent.Loading in contents.drop(beforeTyping))
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a slow answer WHEN searched THEN Loading after 150 ms, then Success`() = runTest {
        // Given
        repository.searchDelayMs = mapOf(QUERY to SLOW_MS)
        repository.searchResult = Outcome.Success(listOf(aShow()))
        subscribe()
        type(QUERY)

        // When
        advanceTimeBy(DEBOUNCE_MS + LOADING_DELAY_MS - 1)
        runCurrent()
        val justBefore = content
        advanceTimeBy(2)
        runCurrent()
        val justAfter = content
        advanceUntilIdle()

        // Then
        assertFalse(justBefore == SearchContent.Loading)
        assertEquals(SearchContent.Loading, justAfter)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a typed query WHEN keyboard Search THEN searched at once and only once`() = runTest {
        // Given
        repository.searchResult = Outcome.Success(listOf(aShow()))
        subscribe()
        type(QUERY)

        // When
        viewModel.onEvent(SearchEvent.Submitted)
        runCurrent()
        val immediately = repository.searchedQueries.toList()
        advanceUntilIdle()

        // Then: the debounce firing later does not search it again
        assertEquals(listOf(QUERY), immediately)
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN an error WHEN keyboard Search on the same query THEN it retries`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Submitted)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a failure WHEN Retry THEN the same query is searched again`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Retry)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a slow retry WHEN Retry again THEN only the last attempt counts`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchDelayMs = mapOf(QUERY to SLOW_MS)
        repository.searchResult = Outcome.Success(listOf(aShow()))
        viewModel.onEvent(SearchEvent.Retry)
        advanceTimeBy(FAST_MS)

        // When
        viewModel.onEvent(SearchEvent.Retry)
        advanceTimeBy(SLOW_MS - 1)
        runCurrent()
        val whileSecondRuns = content
        advanceUntilIdle()

        // Then: the first retry was cancelled; its answer would have arrived by now
        assertEquals(SearchContent.Loading, whileSecondRuns)
        assertEquals(listOf(QUERY, QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a network error WHEN back online THEN it retries by itself`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        type(QUERY)
        advanceUntilIdle()
        repository.searchResult = Outcome.Success(listOf(aShow()))

        // When
        networkMonitor.setOnline(false)
        runCurrent()
        networkMonitor.setOnline(true)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY, QUERY), repository.searchedQueries)
        assertIs<SearchContent.Success>(content)
    }

    @Test
    fun `GIVEN a network error while online WHEN nothing changes THEN no extra request`() =
        runTest {
            // Given: the error happens before the monitor's first value (the current state) arrives
            repository.searchResult = Outcome.Failure(DataError.Network)
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))

            // When
            subscribe()
            advanceUntilIdle()

            // Then
            assertEquals(listOf(QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN a server error WHEN the device is back online THEN no automatic retry`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        networkMonitor.setOnline(false)
        runCurrent()
        networkMonitor.setOnline(true)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(QUERY), repository.searchedQueries)
    }

    @Test
    fun `GIVEN a saved query WHEN recreated THEN it starts loading, never the top-rated list`() =
        runTest {
            // When
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))

            // Then: the in-memory cache died with the process, so a request is certain
            assertEquals(SearchContent.Loading, content)
        }

    @Test
    fun `GIVEN a saved one-character query WHEN recreated THEN TooShort`() = runTest {
        // When
        viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to ONE_CHARACTER)))

        // Then
        assertEquals(SearchContent.TooShort, content)
    }

    @Test
    fun `GIVEN a saved query WHEN recreated THEN shown and searched at once, only once`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Success(listOf(aShow()))
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to QUERY)))

            // When
            subscribe()
            val immediately = repository.searchedQueries.toList()
            advanceUntilIdle()

            // Then: no 350 ms of top-rated list over a query the user already typed
            assertEquals(QUERY, state.query)
            assertEquals(listOf(QUERY), immediately)
            assertEquals(listOf(QUERY), repository.searchedQueries)
        }

    @Test
    fun `GIVEN first launch WHEN created THEN Loading, the index is the only request`() = runTest {
        // Then: no cache yet, so a request is certain (spec R4)
        assertEquals(SearchContent.Loading, content)

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(1, repository.indexRequests)
        assertEquals(emptyList(), repository.searchedQueries)
    }

    @Test
    fun `GIVEN first launch WHEN started THEN the top-rated list at once, no debounce`() = runTest {
        // Given
        repository.indexResult =
            Outcome.Success(listOf(aShow(id = FIRST_ID), aShow(id = SECOND_ID)))

        // When
        subscribe()

        // Then: already there, before any debounce could elapse
        assertEquals(
            listOf(FIRST_ID, SECOND_ID),
            assertIs<SearchContent.TopRated>(content).shows.map {
                it.id
            }
        )
    }

    @Test
    fun `GIVEN search results WHEN the field is cleared THEN the top-rated list again`() = runTest {
        // Given
        repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
        repository.searchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
        subscribe()
        type(QUERY)
        advanceUntilIdle()

        // When
        type(EMPTY_QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(
            listOf(SECOND_ID),
            assertIs<SearchContent.TopRated>(content).shows.map {
                it.id
            }
        )
    }

    @Test
    fun `GIVEN a failed top-rated load WHEN Retry THEN loaded again`() = runTest {
        // Given
        repository.indexResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        subscribe()
        advanceUntilIdle()
        assertEquals(SearchContent.Error(DataError.Server(SERVER_ERROR).toErrorUi()), content)
        repository.indexResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Retry)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.indexRequests)
        assertIs<SearchContent.TopRated>(content)
    }

    @Test
    fun `GIVEN a top-rated network error WHEN back online THEN it loads by itself`() = runTest {
        // Given
        repository.indexResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()
        repository.indexResult = Outcome.Success(listOf(aShow()))

        // When
        networkMonitor.setOnline(false)
        runCurrent()
        networkMonitor.setOnline(true)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.indexRequests)
        assertIs<SearchContent.TopRated>(content)
    }

    @Test
    fun `GIVEN a slow top-rated load WHEN a query is typed THEN only the search results show`() =
        runTest {
            // Given
            repository.indexDelayMs = SLOW_MS
            repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
            repository.searchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
            val contents = subscribe()

            // When
            type(QUERY)
            advanceUntilIdle()

            // Then: the load was cancelled; its list never reached the screen
            assertEquals(
                listOf(FIRST_ID),
                assertIs<SearchContent.Success>(content).shows.map {
                    it.id
                }
            )
            assertTrue(contents.none { it is SearchContent.TopRated })
        }

    @Test
    fun `GIVEN a slow search WHEN the field is cleared THEN only the top-rated list shows`() =
        runTest {
            // Given
            repository.searchDelayMs = mapOf(QUERY to SLOW_MS)
            repository.searchResult = Outcome.Success(listOf(aShow(id = FIRST_ID)))
            repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
            val contents = subscribe()
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + LOADING_DELAY_MS + 1)

            // When
            type(EMPTY_QUERY)
            advanceUntilIdle()

            // Then: the search was cancelled; its results never reached the screen
            assertEquals(
                listOf(SECOND_ID),
                assertIs<SearchContent.TopRated>(content).shows.map {
                    it.id
                }
            )
            assertTrue(contents.none { it is SearchContent.Success })
        }

    @Test
    fun `GIVEN a fast top-rated load WHEN the field is cleared THEN Loading is never shown`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Success(listOf(aShow()))
            repository.indexDelayMs = FAST_MS
            val contents = subscribe()
            advanceUntilIdle()
            type(QUERY)
            advanceUntilIdle()
            val beforeClearing = contents.size

            // When
            type(EMPTY_QUERY)
            advanceUntilIdle()

            // Then
            assertFalse(SearchContent.Loading in contents.drop(beforeClearing))
            assertIs<SearchContent.TopRated>(content)
        }

    @Test
    fun `GIVEN a slow top-rated load WHEN the field is cleared THEN Loading after 150 ms`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Success(listOf(aShow()))
            subscribe()
            advanceUntilIdle()
            type(QUERY)
            advanceUntilIdle()
            repository.indexDelayMs = SLOW_MS

            // When
            type(EMPTY_QUERY)
            advanceTimeBy(DEBOUNCE_MS + LOADING_DELAY_MS - 1)
            runCurrent()
            val justBefore = content
            advanceTimeBy(2)
            runCurrent()
            val justAfter = content
            advanceUntilIdle()

            // Then
            assertIs<SearchContent.Success>(justBefore)
            assertEquals(SearchContent.Loading, justAfter)
            assertIs<SearchContent.TopRated>(content)
        }

    @Test
    fun `GIVEN a top-rated error WHEN keyboard Search THEN it retries`() = runTest {
        // Given
        repository.indexResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()
        repository.indexResult = Outcome.Success(listOf(aShow()))

        // When
        viewModel.onEvent(SearchEvent.Submitted)
        advanceUntilIdle()

        // Then
        assertEquals(2, repository.indexRequests)
        assertIs<SearchContent.TopRated>(content)
    }

    @Test
    fun `GIVEN a saved blank query WHEN recreated THEN Loading, then the top-rated list`() =
        runTest {
            // Given
            repository.indexResult = Outcome.Success(listOf(aShow(id = SECOND_ID)))
            viewModel = createViewModel(SavedStateHandle(mapOf(KEY_QUERY to BLANK_QUERY)))
            assertEquals(SearchContent.Loading, content)

            // When
            subscribe()

            // Then
            assertEquals(
                listOf(SECOND_ID),
                assertIs<SearchContent.TopRated>(content).shows.map {
                    it.id
                }
            )
            assertEquals(emptyList(), repository.searchedQueries)
        }

    @Test
    fun `GIVEN results with posters WHEN they arrive THEN Loading until the posters are ready`() =
        runTest {
            // Given
            repository.searchResult = Outcome.Success(listOf(aShow(posterSmallUrl = POSTER)))
            subscribe()
            advanceUntilIdle()
            imagePreloader.batches.clear()
            imagePreloader.delayMs = SLOW_MS

            // When
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + SLOW_MS - 1)
            runCurrent()
            val whilePreloading = content
            advanceUntilIdle()

            // Then
            assertEquals(SearchContent.Loading, whilePreloading)
            assertIs<SearchContent.Success>(content)
            assertEquals(listOf(listOf(POSTER)), imagePreloader.batches)
        }

    @Test
    fun `GIVEN slow posters WHEN a newer query arrives THEN the wait is cancelled, only newer results`() =
        runTest {
            // Given
            repository.searchResults = mapOf(
                QUERY to Outcome.Success(listOf(aShow(name = SHOW_NAME, posterSmallUrl = POSTER))),
                NEWER_QUERY to Outcome.Success(listOf(aShow(name = NEWER_SHOW_NAME)))
            )
            val contents = subscribe()
            advanceUntilIdle()
            imagePreloader.delayMs = SLOW_MS
            type(QUERY)
            advanceTimeBy(DEBOUNCE_MS + FAST_MS)

            // When
            imagePreloader.delayMs = 0
            type(NEWER_QUERY)
            advanceUntilIdle()

            // Then: the older results never reached the screen
            assertEquals(
                NEWER_SHOW_NAME,
                assertIs<SearchContent.Success>(content).shows.single().name
            )
            assertTrue(
                contents.filterIsInstance<SearchContent.Success>().none {
                    it.shows.single().name ==
                        SHOW_NAME
                }
            )
        }

    @Test
    fun `GIVEN many results WHEN they arrive THEN only the posters of the first 8 rows`() =
        runTest {
            // Given: 10 rows, the second without a poster
            val shows = (1..TEN).map { id ->
                aShow(
                    id = id,
                    posterSmallUrl = (POSTER + id).takeIf {
                        id !=
                            2
                    }
                )
            }
            repository.searchResult = Outcome.Success(shows)
            subscribe()
            advanceUntilIdle()
            imagePreloader.batches.clear()

            // When
            type(QUERY)
            advanceUntilIdle()

            // Then
            val expected = (1..VISIBLE_ROWS).filter { it != 2 }.map { POSTER + it }
            assertEquals(listOf(expected), imagePreloader.batches)
        }

    @Test
    fun `GIVEN a failed search WHEN it arrives THEN nothing is preloaded`() = runTest {
        // Given
        repository.searchResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()
        imagePreloader.batches.clear()

        // When
        type(QUERY)
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), imagePreloader.batches)
    }

    @Test
    fun `GIVEN the top-rated list WHEN it arrives THEN its posters are preloaded too`() = runTest {
        // Given
        repository.indexResult = Outcome.Success(listOf(aShow(posterSmallUrl = POSTER)))

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(listOf(listOf(POSTER)), imagePreloader.batches)
    }

    @Test
    fun `GIVEN 101 characters WHEN typed THEN 100 kept, also in saved state`() = runTest {
        // Given
        val handle = SavedStateHandle()
        viewModel = createViewModel(handle)
        subscribe()

        // When
        type(LETTER.repeat(MAX_LENGTH + 1))
        runCurrent()

        // Then
        assertEquals(LETTER.repeat(MAX_LENGTH), state.query)
        assertEquals(LETTER.repeat(MAX_LENGTH), handle.get<String>(KEY_QUERY))
    }

    @Test
    fun `GIVEN an emoji across the limit WHEN typed THEN dropped whole, never cut in half`() =
        runTest {
            // Given
            subscribe()

            // When: 99 letters plus a two-char emoji is 101 characters.
            type(LETTER.repeat(MAX_LENGTH - 1) + EMOJI)
            runCurrent()

            // Then
            assertEquals(LETTER.repeat(MAX_LENGTH - 1), state.query)
        }

    @Test
    fun `GIVEN results WHEN a show is clicked THEN one NavigateToDetail effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(SearchEvent.ShowClicked(FIRST_ID, SHOW_NAME))

            // Then
            assertEquals(SearchEffect.NavigateToDetail(FIRST_ID, SHOW_NAME), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `GIVEN a link no app can open WHEN reported THEN a message effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(SearchEvent.LinkFailed)

            // Then
            assertEquals(SearchEffect.ShowMessage(R.string.error_no_app_for_link), awaitItem())
        }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val QUERY = "girls"
        const val PARTIAL_QUERY = "gi"
        const val NEWER_QUERY = "gossip"
        const val BLANK_QUERY = "  "
        const val EMPTY_QUERY = ""
        const val ONE_CHARACTER = "g"
        const val NO_RESULTS_QUERY = "zzzz"
        const val SHOW_NAME = "Girls"
        const val NEWER_SHOW_NAME = "Gossip Girl"
        const val LETTER = "a"
        const val POSTER = "https://static.tvmaze.com/poster"
        const val TEN = 10
        const val VISIBLE_ROWS = 8
        const val EMOJI = "\uD83D\uDE00"
        const val MAX_LENGTH = 100
        const val FIRST_ID = 139
        const val SECOND_ID = 525
        const val SERVER_ERROR = 503
        const val DEBOUNCE_MS = 350L
        const val TYPING_GAP_MS = 100L
        const val FAST_MS = 100L
        const val SLOW_MS = 2_000L
    }
}
