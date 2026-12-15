package com.alvarorevilla.showscout.core.architecture.presentation

import kotlin.test.assertEquals
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Test

/**
 * The runner on a queued dispatcher (the main thread's shape): every new attempt cancels the
 * running one in the call, and nothing of a replaced attempt reaches the collector after the
 * replacement, at any interleaving. The collector is the observer itself, so what it receives is
 * exactly what a ViewModel would dispatch.
 */
class LatestAttemptRunnerTest {

    private val started = mutableListOf<String>()
    private val cancelled = mutableListOf<String>()

    /** [FIRST] answers once [firstAnswer] completes; every other request answers at once. */
    private fun fetch(request: String, firstAnswer: CompletableDeferred<Unit>): Flow<String> =
        flow {
            started += request
            try {
                if (request == FIRST) firstAnswer.await()
            } catch (e: CancellationException) {
                cancelled += request
                throw e
            }
            emit(request)
        }

    /** A runner whose results are collected until the test ends, each one recorded. */
    private fun TestScope.collected(
        runner: LatestAttemptRunner<String>,
        delivered: MutableList<String>,
        fetch: (String) -> Flow<String>
    ) {
        backgroundScope.launch { runner.results(fetch).collect { delivered += it } }
        runCurrent()
    }

    @Test
    fun `GIVEN an answer on its way WHEN replaced any number of tasks later THEN never delivered`() =
        runTest {
            // Given: for each interleaving, the first answer is released and the replacement is
            // that many tasks behind it (a tap arriving while the answer is being delivered)
            val lateInterleavings = (0..INTERLEAVINGS).filter { tasksBehind ->
                val runner = LatestAttemptRunner(FIRST)
                val firstAnswer = CompletableDeferred<Unit>()
                val delivered = mutableListOf<String>()
                var deliveredBeforeReplace = 0
                val collector = launch {
                    runner.results { request -> fetch(request, firstAnswer) }
                        .collect { delivered += it }
                }
                runCurrent()
                firstAnswer.complete(Unit)

                // When
                launch {
                    repeat(tasksBehind) { yield() }
                    deliveredBeforeReplace = delivered.size
                    runner.replace(SECOND)
                }
                advanceUntilIdle()
                collector.cancel()

                // Then (below): after the replacement, only the new attempt's answer arrives
                delivered.drop(deliveredBeforeReplace) != listOf(SECOND)
            }

            // Then
            assertEquals(emptyList(), lateInterleavings)
        }

    @Test
    fun `GIVEN a running attempt WHEN replaced THEN cancelled in the call, before any dispatch`() =
        runTest {
            // Given
            val runner = LatestAttemptRunner(FIRST)
            var running: Job? = null
            collected(runner, mutableListOf()) { _ ->
                flow {
                    running = currentCoroutineContext()[Job]
                    awaitCancellation()
                }
            }

            // When
            runner.replace(SECOND)

            // Then: no task ran since the call, and the first attempt is already cancelled
            assertEquals(true, running?.isCancelled)
        }

    @Test
    fun `GIVEN the same request WHEN replaced by itself THEN it runs again`() = runTest {
        // Given
        val firstAnswer = CompletableDeferred<Unit>()
        val runner = LatestAttemptRunner(FIRST)
        val delivered = mutableListOf<String>()
        collected(runner, delivered) { request -> fetch(request, firstAnswer) }

        // When: a Retry of the same request
        runner.replace(FIRST)
        runCurrent()
        firstAnswer.complete(Unit)
        runCurrent()

        // Then: the first attempt was cancelled, the second ran and answered
        assertEquals(listOf(FIRST, FIRST), started)
        assertEquals(listOf(FIRST), cancelled)
        assertEquals(listOf(FIRST), delivered)
    }

    @Test
    fun `GIVEN answers already buffered WHEN the attempt is replaced THEN they never arrive`() =
        runTest {
            // Given: an attempt answering twice without suspending, both answers queued
            val runner = LatestAttemptRunner(FIRST)
            val delivered = mutableListOf<String>()
            backgroundScope.launch {
                runner.results { request ->
                    flowOf(request + FIRST_ANSWER, request + SECOND_ANSWER)
                }
                    .collect { answer ->
                        delivered += answer
                        // When: replaced as the first answer arrives
                        if (delivered.size == 1) runner.replace(SECOND)
                    }
            }
            runCurrent()

            // Then: the replaced attempt's second answer is dropped; the new attempt's two arrive
            assertEquals(
                listOf(FIRST + FIRST_ANSWER, SECOND + FIRST_ANSWER, SECOND + SECOND_ANSWER),
                delivered
            )
        }

    @Test
    fun `GIVEN a replacement WHEN read THEN the requested value is the new one`() = runTest {
        // Given
        val runner = LatestAttemptRunner(FIRST)

        // When
        runner.replace(SECOND)

        // Then
        assertEquals(SECOND, runner.requested)
    }

    private companion object {
        const val FIRST = "first"
        const val SECOND = "second"
        const val FIRST_ANSWER = "#1"
        const val SECOND_ANSWER = "#2"

        /** How many tasks behind an answer the replacement is tried at. */
        const val INTERLEAVINGS = 12
    }
}
