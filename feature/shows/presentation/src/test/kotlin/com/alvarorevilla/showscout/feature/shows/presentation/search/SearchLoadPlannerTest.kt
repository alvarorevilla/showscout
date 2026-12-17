package com.alvarorevilla.showscout.feature.shows.presentation.search

import com.alvarorevilla.showscout.core.testing.recordingCancellation
import com.alvarorevilla.showscout.feature.shows.testing.FROM_QUERY
import kotlin.test.assertEquals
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

/** Which load the planner runs, when, and that each new one cancels the one before. */
class SearchLoadPlannerTest {

    private val started = mutableListOf<String>()
    private val canceled = mutableListOf<String>()
    private val answered = mutableListOf<String>()
    private var fetchMs = FETCH_MS

    private fun fetch(query: String): Flow<String> = flow {
        started += query
        recordingCancellation(onCanceled = { canceled += query }) { delay(fetchMs) }
        emit(query)
    }

    private fun TestScope.plannerFor(initialQuery: String = BLANK_QUERY): SearchLoadPlanner {
        val planner = SearchLoadPlanner(initialQuery)
        backgroundScope.launch { planner.results(::fetch).collect { answered += it } }
        runCurrent()
        return planner
    }

    /** `advanceUntilIdle` skips `backgroundScope`'s delays, so time is moved on explicitly. */
    private fun TestScope.settle() {
        advanceTimeBy(SETTLE_MS)
        runCurrent()
    }

    @Test
    fun `GIVEN the initial text WHEN collected THEN it loads at once, no debounce`() = runTest {
        // When
        plannerFor(FROM_QUERY)

        // Then
        assertEquals(listOf(FROM_QUERY), started)
    }

    @Test
    fun `GIVEN a typed text WHEN the debounce runs THEN it loads only after 350 ms`() = runTest {
        // Given
        val planner = plannerFor()
        settle()

        // When
        planner.type(FROM_QUERY)
        advanceTimeBy(DEBOUNCE_MS - 1)
        runCurrent()
        val beforeDebounce = started.toList()
        advanceTimeBy(1)
        runCurrent()

        // Then
        assertEquals(listOf(BLANK_QUERY), beforeDebounce)
        assertEquals(listOf(BLANK_QUERY, FROM_QUERY), started)
    }

    @Test
    fun `GIVEN fast typing WHEN the debounce elapses THEN only the last text loads`() = runTest {
        // Given
        val planner = plannerFor()
        settle()

        // When
        planner.type(PARTIAL_QUERY)
        advanceTimeBy(TYPING_GAP_MS)
        planner.type(FROM_QUERY)
        settle()

        // Then
        assertEquals(listOf(BLANK_QUERY, FROM_QUERY), started)
    }

    @Test
    fun `GIVEN a blank or one-character text WHEN typed THEN no debounce`() = runTest {
        // Given
        val planner = plannerFor(FROM_QUERY)
        settle()

        // When
        planner.type(ONE_CHARACTER)
        runCurrent()
        planner.type(BLANK_QUERY)
        runCurrent()

        // Then: both started at once, as typed
        assertEquals(listOf(FROM_QUERY, ONE_CHARACTER, BLANK_QUERY), started)
    }

    @Test
    fun `GIVEN a running load WHEN a text is typed THEN canceled at once, before the debounce`() =
        runTest {
            // Given
            fetchMs = SLOW_MS
            val planner = plannerFor(FROM_QUERY)

            // When
            planner.type(NEWER_QUERY)
            runCurrent()
            val canceledAtOnce = canceled.toList()
            settle()

            // Then
            assertEquals(listOf(FROM_QUERY), canceledAtOnce)
            assertEquals(listOf(NEWER_QUERY), answered)
        }

    @Test
    fun `GIVEN a typed text WHEN submitted during its debounce THEN it loads at once, once`() =
        runTest {
            // Given
            val planner = plannerFor()
            settle()
            planner.type(FROM_QUERY)

            // When
            planner.submit()
            runCurrent()
            val immediately = started.toList()
            settle()

            // Then
            assertEquals(listOf(BLANK_QUERY, FROM_QUERY), immediately)
            assertEquals(listOf(BLANK_QUERY, FROM_QUERY), started)
        }

    @Test
    fun `GIVEN a search that ran WHEN submitted THEN no new load`() = runTest {
        // Given
        val planner = plannerFor(FROM_QUERY)
        settle()

        // When
        planner.submit()
        settle()

        // Then
        assertEquals(listOf(FROM_QUERY), started)
    }

    @Test
    fun `GIVEN a running load WHEN Retry THEN it is canceled and the same text runs at once`() =
        runTest {
            // Given
            fetchMs = SLOW_MS
            val planner = plannerFor(FROM_QUERY)
            advanceTimeBy(FAST_MS)

            // When
            planner.retry()
            runCurrent()
            val canceledAtOnce = canceled.toList()
            val startedAtOnce = started.toList()
            settle()

            // Then: the old load canceled and the same text started in the call, no time passing
            assertEquals(listOf(FROM_QUERY), canceledAtOnce)
            assertEquals(listOf(FROM_QUERY, FROM_QUERY), startedAtOnce)
            assertEquals(listOf(FROM_QUERY), answered)
        }

    @Test
    fun `GIVEN a text typed while another loads WHEN Retry THEN the new text at once`() = runTest {
        // Given
        fetchMs = SLOW_MS
        val planner = plannerFor(FROM_QUERY)
        planner.type(NEWER_QUERY)

        // When: Retry during the new text's debounce
        planner.retry()
        runCurrent()

        // Then
        assertEquals(listOf(FROM_QUERY, NEWER_QUERY), started)
        assertEquals(listOf(FROM_QUERY), canceled)
    }

    @Test
    fun `GIVEN an answer due at the instant of Retry WHEN Retry THEN canceled, never completed`() =
        runTest {
            // Given: the load's answer is due now, its resumption still queued
            fetchMs = SLOW_MS
            val planner = plannerFor(FROM_QUERY)
            advanceTimeBy(SLOW_MS)

            // When
            planner.retry()
            settle()

            // Then: the superseded request was canceled in the call, not left to complete first
            assertEquals(listOf(FROM_QUERY), canceled)
            assertEquals(listOf(FROM_QUERY), answered)
        }

    @Test
    fun `GIVEN answers of a load already buffered WHEN Retry replaces it THEN they never arrive`() =
        runTest {
            // Given: a load answering twice without suspending, both answers queued for delivery
            val planner = SearchLoadPlanner(FROM_QUERY)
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
                listOf(
                    FROM_QUERY + FIRST_ANSWER,
                    FROM_QUERY + FIRST_ANSWER,
                    FROM_QUERY + SECOND_ANSWER
                ),
                delivered
            )
        }

    private companion object {
        const val ONE_CHARACTER = "f"
        const val PARTIAL_QUERY = "fr"
        const val NEWER_QUERY = "lost"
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
