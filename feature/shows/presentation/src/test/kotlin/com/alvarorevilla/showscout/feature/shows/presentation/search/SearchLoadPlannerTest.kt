package com.alvarorevilla.showscout.feature.shows.presentation.search

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The planner on its own, with virtual time: which load runs, when, and that each new one cancels
 * the one before. The fetch records every start, cancellation and answer.
 */
class SearchLoadPlannerTest {

    private val started = mutableListOf<String>()
    private val cancelled = mutableListOf<String>()
    private val answered = mutableListOf<String>()
    private var fetchMs = FETCH_MS

    private fun fetch(query: String): Flow<String> = flow {
        started += query
        try {
            delay(fetchMs)
        } catch (e: CancellationException) {
            cancelled += query
            throw e
        }
        emit(query)
    }

    /** A planner whose results are collected for the rest of the test. */
    private fun TestScope.plannerFor(initialText: String = EMPTY_QUERY): SearchLoadPlanner {
        val planner = SearchLoadPlanner(initialText)
        backgroundScope.launch { planner.results(::fetch).collect { answered += it } }
        runCurrent()
        return planner
    }

    /**
     * Lets every pending load finish. The collector lives in `backgroundScope`, whose delays
     * `advanceUntilIdle` does not wait for, so time is moved on explicitly.
     */
    private fun TestScope.settle() {
        advanceTimeBy(SETTLE_MS)
        runCurrent()
    }

    @Test
    fun `GIVEN the initial text WHEN collected THEN it loads at once, no debounce`() = runTest {
        // When
        plannerFor(QUERY)

        // Then
        assertEquals(listOf(QUERY), started)
    }

    @Test
    fun `GIVEN a typed text WHEN the debounce runs THEN it loads only after 350 ms`() = runTest {
        // Given
        val planner = plannerFor()
        settle()

        // When
        planner.type(QUERY)
        advanceTimeBy(DEBOUNCE_MS - 1)
        runCurrent()
        val beforeDebounce = started.toList()
        advanceTimeBy(1)
        runCurrent()

        // Then
        assertEquals(listOf(EMPTY_QUERY), beforeDebounce)
        assertEquals(listOf(EMPTY_QUERY, QUERY), started)
    }

    @Test
    fun `GIVEN fast typing WHEN the debounce elapses THEN only the last text loads`() = runTest {
        // Given
        val planner = plannerFor()
        settle()

        // When
        planner.type(PARTIAL_QUERY)
        advanceTimeBy(TYPING_GAP_MS)
        planner.type(QUERY)
        settle()

        // Then
        assertEquals(listOf(EMPTY_QUERY, QUERY), started)
    }

    @Test
    fun `GIVEN a blank or one-character text WHEN typed THEN no debounce`() = runTest {
        // Given
        val planner = plannerFor(QUERY)
        settle()

        // When
        planner.type(ONE_CHARACTER)
        runCurrent()
        planner.type(BLANK_TEXT)
        runCurrent()

        // Then: both started at once, as typed
        assertEquals(listOf(QUERY, ONE_CHARACTER, EMPTY_QUERY), started)
    }

    @Test
    fun `GIVEN a running load WHEN a new text is typed THEN cancelled at once, before the debounce`() =
        runTest {
            // Given
            fetchMs = SLOW_MS
            val planner = plannerFor(QUERY)

            // When
            planner.type(NEWER_QUERY)
            runCurrent()

            // Then
            assertEquals(listOf(QUERY), cancelled)
            settle()
            assertEquals(listOf(NEWER_QUERY), answered)
        }

    @Test
    fun `GIVEN the same search with other spaces WHEN typed THEN nothing restarts`() = runTest {
        // Given
        val planner = plannerFor(TWO_WORDS)
        settle()

        // When
        val isNew = planner.isNewSearch(TWO_WORDS_SPACED + SPACE)
        planner.type(TWO_WORDS_SPACED + SPACE)
        settle()

        // Then
        assertFalse(isNew)
        assertEquals(listOf(TWO_WORDS), started)
        assertEquals(TWO_WORDS, planner.query)
    }

    @Test
    fun `GIVEN a typed text WHEN submitted during its debounce THEN it loads at once, once`() =
        runTest {
            // Given
            val planner = plannerFor()
            settle()
            planner.type(QUERY)

            // When
            planner.submit(failed = false)
            runCurrent()
            val immediately = started.toList()
            settle()

            // Then
            assertEquals(listOf(EMPTY_QUERY, QUERY), immediately)
            assertEquals(listOf(EMPTY_QUERY, QUERY), started)
        }

    @Test
    fun `GIVEN a search that ran and succeeded WHEN submitted THEN no new load`() = runTest {
        // Given
        val planner = plannerFor(QUERY)
        settle()

        // When
        planner.submit(failed = false)
        settle()

        // Then
        assertEquals(listOf(QUERY), started)
    }

    @Test
    fun `GIVEN a failed search WHEN submitted THEN the same text again, at once`() = runTest {
        // Given
        val planner = plannerFor(QUERY)
        settle()

        // When
        planner.submit(failed = true)
        runCurrent()

        // Then
        assertEquals(listOf(QUERY, QUERY), started)
    }

    @Test
    fun `GIVEN a running load WHEN Retry THEN it is cancelled and the same text runs at once`() =
        runTest {
            // Given
            fetchMs = SLOW_MS
            val planner = plannerFor(QUERY)
            advanceTimeBy(FAST_MS)

            // When
            planner.retry()
            runCurrent()

            // Then
            assertEquals(listOf(QUERY), cancelled)
            assertEquals(listOf(QUERY, QUERY), started)
            settle()
            assertEquals(listOf(QUERY), answered)
        }

    @Test
    fun `GIVEN a text typed while another loads WHEN Retry THEN the new text at once`() = runTest {
        // Given
        fetchMs = SLOW_MS
        val planner = plannerFor(QUERY)
        planner.type(NEWER_QUERY)

        // When: Retry during the new text's debounce
        planner.retry()
        runCurrent()

        // Then
        assertEquals(listOf(QUERY, NEWER_QUERY), started)
        assertTrue(QUERY in cancelled)
    }

    @Test
    fun `GIVEN a text WHEN asked for its query THEN normalized`() = runTest {
        // Given
        val planner = plannerFor()

        // When
        planner.type(TWO_WORDS_SPACED)

        // Then
        assertEquals(TWO_WORDS, planner.query)
    }

    @Test
    fun `GIVEN an answer due at the instant of Retry WHEN Retry THEN cancelled, never completed`() =
        runTest {
            // Given: the load's answer is due now, its resumption still queued
            fetchMs = SLOW_MS
            val planner = plannerFor(QUERY)
            advanceTimeBy(SLOW_MS)

            // When
            planner.retry()
            settle()

            // Then: the superseded request was cancelled in the call, not left to complete first
            assertEquals(listOf(QUERY), cancelled)
            assertEquals(listOf(QUERY), answered)
        }

    @Test
    fun `GIVEN answers of a load already buffered WHEN Retry replaces it THEN they never arrive`() =
        runTest {
            // Given: a load answering twice without suspending, both answers queued for delivery
            val planner = SearchLoadPlanner(QUERY)
            val delivered = mutableListOf<String>()
            backgroundScope.launch {
                planner.results { query -> flowOf(query + FIRST_ANSWER, query + SECOND_ANSWER) }
                    .collect { answer ->
                        delivered += answer
                        // When: Retry as the first answer arrives
                        if (delivered.size == 1) planner.retry()
                    }
            }
            settle()

            // Then: the replaced attempt's second answer is dropped; the Retry's two arrive
            assertEquals(
                listOf(QUERY + FIRST_ANSWER, QUERY + FIRST_ANSWER, QUERY + SECOND_ANSWER),
                delivered
            )
        }

    private companion object {
        const val EMPTY_QUERY = ""
        const val BLANK_TEXT = "  "
        const val ONE_CHARACTER = "f"
        const val PARTIAL_QUERY = "fr"
        const val QUERY = "from"
        const val NEWER_QUERY = "lost"
        const val TWO_WORDS = "the office"
        const val TWO_WORDS_SPACED = " the  office"
        const val SPACE = " "
        const val FIRST_ANSWER = "#1"
        const val SECOND_ANSWER = "#2"
        const val FETCH_MS = 10L
        const val FAST_MS = 100L
        const val SLOW_MS = 2_000L
        const val SETTLE_MS = 60_000L
        const val TYPING_GAP_MS = 100L

        /** The 350 ms debounce, pinned here: changing it must fail these tests. */
        const val DEBOUNCE_MS = 350L
    }
}
