package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.testing.recordingCancellation
import com.alvarorevilla.showscout.feature.shows.domain.ShowOutcome
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.repository.ShowRepository
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetHighlyRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Test

/**
 * Under random use, on a queued and an eager main dispatcher, every content belongs to the field's
 * text, no superseded request completes, and the idle content is the field's.
 */
class SearchFuzzTest {

    private val violations = mutableListOf<String>()
    private lateinit var viewModel: SearchViewModel

    /** Moved on by each new search shown and each Retry; no older epoch's request completes. */
    private var epoch = 0
    private var shownQuery = EMPTY_QUERY

    /** A typed text whose snapshot apply waits for the next frame, as Compose sends it. */
    private var applyPending = false

    private val fieldQuery get() = SearchQuery.normalize(viewModel.searchField.text.toString())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `GIVEN random edits, retries, reconnections, failures WHEN run THEN the field's content`() {
        // Given
        val failedRuns = mutableMapOf<String, String>()

        // When
        SEEDS.forEach { seed ->
            listOf(QUEUED, EAGER).forEach { eager ->
                violations.clear()
                epoch = 0
                shownQuery = EMPTY_QUERY
                applyPending = false
                val main = if (eager) UnconfinedTestDispatcher() else StandardTestDispatcher()
                Dispatchers.setMain(main)
                val finalCheck = assertionFailure { runTest { runScenario(seed, eager) } }
                (violations + listOfNotNull(finalCheck)).firstOrNull()
                    ?.let { failedRuns[listOf(seed, eager).joinToString(RUN_SEPARATOR)] = it }
            }
        }

        // Then
        assertEquals(emptyMap(), failedRuns.entries.take(SHOWN_FAILURES).associate { it.toPair() })
    }

    private fun assertionFailure(block: () -> Unit): String? = try {
        block()
        null
    } catch (e: AssertionError) {
        e.message ?: FINAL_CHECK_FAILED
    }

    /** One scenario: [OPERATIONS] random operations, then idle, then the final checks. */
    private fun TestScope.runScenario(seed: Int, eager: Boolean) {
        val random = Random(seed)
        val repository = SpyRepository(Random(seed * SEED_SPREAD + SEED_OFFSET))
        val networkMonitor = TestNetworkMonitor(online = true)
        viewModel = SearchViewModel(
            SavedStateHandle(),
            SearchShowsUseCase(repository),
            GetHighlyRatedShowsUseCase(repository),
            networkMonitor,
            FakeImagePreloader(delayMs = random.nextLong(0, MAX_PRELOAD_MS))
        )
        // Unconfined: sees each state the screen would get, as it gets it.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { state -> onShown(state, eager) }
        }
        runCurrent()
        repeat(OPERATIONS) { runOperation(random, networkMonitor) }
        sendPendingApply()
        advanceUntilIdle()
        checkFinal(seed, repository)
    }

    private fun onShown(state: SearchState, eager: Boolean) {
        if (state.query != shownQuery) {
            shownQuery = state.query
            nextEpoch()
        }
        check(OWN_QUERY, state.query, state.content)
        if (eager) check(EMITTED, fieldQuery, state.content)
    }

    private fun nextEpoch() {
        epoch++
    }

    private fun TestScope.runOperation(random: Random, networkMonitor: TestNetworkMonitor) {
        val operation = random.nextInt(OPERATION_KINDS)
        // Only time passing ends the frame: typing, Retry, Search or a reconnection before it
        // share the one apply, as within one frame.
        val applyDue = applyPending && operation == WAIT
        when (operation) {
            in TYPING -> {
                viewModel.searchField.setTextAndPlaceCursorAtEnd(TEXTS[random.nextInt(TEXTS.size)])
                if (random.nextInt(DEFERRED_APPLY_ODDS) == 0) {
                    applyPending = true
                } else {
                    sendPendingApply(force = true)
                    if (random.nextBoolean()) runCurrent()
                }
            }

            WAIT -> advanceTimeBy(random.nextLong(0, MAX_WAIT_MS))

            RETRY -> {
                nextEpoch()
                viewModel.onEvent(SearchEvent.RetryClicked)
            }

            SUBMIT -> viewModel.onEvent(SearchEvent.Submitted)

            else -> networkMonitor.reconnect(this)
        }
        if (applyDue) sendPendingApply()
    }

    private fun sendPendingApply(force: Boolean = false) {
        if (!applyPending && !force) return
        applyPending = false
        Snapshot.sendApplyNotifications()
    }

    /** Records a violation if [content] does not belong to [query]. */
    private fun check(where: String, query: String, content: SearchContent) {
        val belongs = when (content) {
            is SearchContent.Success -> content.shows.single().name == RESULT_PREFIX + query
            is SearchContent.Empty -> content.query == query
            is SearchContent.HighlyRated -> query.isEmpty()
            SearchContent.TooShort -> SearchQuery.parse(query) == SearchQuery.Parsed.TooShort
            SearchContent.Loading -> SearchQuery.parse(query) != SearchQuery.Parsed.TooShort
            is SearchContent.Error -> true
        }
        if (!belongs) violations += listOf(where, content, query).joinToString(SEPARATOR)
    }

    private fun checkFinal(seed: Int, repository: SpyRepository) {
        val run = seed.toString()
        val query = fieldQuery
        val content = viewModel.state.value.content
        check(FINAL, query, content)
        when (SearchQuery.parse(query)) {
            SearchQuery.Parsed.Blank -> assertIs<SearchContent.HighlyRated>(content, run)

            SearchQuery.Parsed.TooShort -> assertEquals(SearchContent.TooShort, content, run)

            is SearchQuery.Parsed.Valid -> {
                assertTrue(
                    content is SearchContent.Success || content is SearchContent.Error,
                    listOf(run, content, query).joinToString(SEPARATOR)
                )
                assertEquals(
                    query,
                    repository.searched.last(),
                    listOf(run, LAST_REQUEST).joinToString(SEPARATOR)
                )
            }
        }
        assertEquals(repository.started, repository.completed + repository.cancelled, run)
    }

    /**
     * Answers "R:<query>" after a random delay, fails at random, and checks when it completes that
     * no newer text or Retry superseded it.
     */
    private inner class SpyRepository(private val random: Random) : ShowRepository {
        var started = 0
        var completed = 0
        var cancelled = 0
        val searched = mutableListOf<String>()

        override suspend fun search(query: SearchQuery): ShowOutcome<List<Show>> {
            started++
            searched += query.value
            // With the queued dispatcher the state of a new search can reach the screen after its
            // request starts: such a request belongs to the epoch that state is about to open.
            val requestEpoch = if (query.value == shownQuery) epoch else epoch + 1
            recordingCancellation(onCancelled = { cancelled++ }) {
                delay(random.nextLong(0, MAX_SEARCH_MS))
            }
            completed++
            if (requestEpoch != epoch) {
                violations += listOf(SUPERSEDED, query.value).joinToString(SEPARATOR)
            }
            return if (random.nextInt(FAILURE_ODDS) == 0) {
                Outcome.Failure(DataError.Network)
            } else {
                Outcome.Success(listOf(aShow(name = RESULT_PREFIX + query.value)))
            }
        }

        override suspend fun getIndex(): ShowOutcome<List<Show>> {
            delay(random.nextLong(0, MAX_INDEX_MS))
            return Outcome.Success(listOf(aShow(name = HIGHLY_RATED_NAME)))
        }

        override suspend fun getById(id: Int): ShowOutcome<Show> =
            Outcome.Failure(DataError.Unknown)
    }

    private companion object {
        /** 256 fixed seeds: deterministic, and every one runs in virtual time. */
        val SEEDS = 0 until 256
        const val OPERATIONS = 60
        const val OPERATION_KINDS = 7
        val TYPING = 0..2
        const val WAIT = 3
        const val RETRY = 4
        const val SUBMIT = 5
        const val SHOWN_FAILURES = 5
        const val SEED_SPREAD = 31
        const val SEED_OFFSET = 7
        const val MAX_PRELOAD_MS = 200L
        const val MAX_WAIT_MS = 700L
        const val MAX_SEARCH_MS = 900L
        const val MAX_INDEX_MS = 400L
        const val FAILURE_ODDS = 4
        const val DEFERRED_APPLY_ODDS = 3
        const val EMPTY_QUERY = ""
        const val RESULT_PREFIX = "R:"
        const val HIGHLY_RATED_NAME = "TOP"
        const val EMITTED = "emitted"
        const val OWN_QUERY = "own query"
        const val FINAL = "final"
        const val SUPERSEDED = "superseded request completed"
        const val FINAL_CHECK_FAILED = "final check failed"
        const val QUEUED = false
        const val RUN_SEPARATOR = "/"
        const val SEPARATOR = " | "
        const val LAST_REQUEST = "last request"
        const val EAGER = true

        /** With spaces, a no-break space, one character and blank, as typed or pasted. */
        val TEXTS = listOf(
            EMPTY_QUERY,
            SPACE,
            ONE_CHARACTER,
            TWO_CHARACTERS,
            TWO_CHARACTERS_SPACE,
            QUERY,
            QUERY_SPACE,
            SPACE_QUERY,
            NEWER_QUERY,
            TWO_WORDS,
            TWO_WORDS_TWO_SPACES,
            TWO_WORDS_NO_BREAK_SPACE
        )
        const val SPACE = " "
        const val ONE_CHARACTER = "f"
        const val TWO_CHARACTERS = "fr"
        const val TWO_CHARACTERS_SPACE = "fr "
        const val QUERY = "from"
        const val QUERY_SPACE = "from "
        const val SPACE_QUERY = " from"
        const val NEWER_QUERY = "lost"
        const val TWO_WORDS = "lo st"
        const val TWO_WORDS_TWO_SPACES = "lo  st"
        const val TWO_WORDS_NO_BREAK_SPACE = "lo\u00A0st"
    }
}
