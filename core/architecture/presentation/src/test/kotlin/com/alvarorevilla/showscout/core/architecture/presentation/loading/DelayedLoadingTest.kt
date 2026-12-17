package com.alvarorevilla.showscout.core.architecture.presentation.loading

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The skeleton appears only for slow answers, once, and never after the work ends. */
class DelayedLoadingTest {

    private var loadings = 0

    @Test
    fun `GIVEN a fast block WHEN it finishes THEN no loading and its result`() = runTest {
        // When
        val result = withDelayedLoading(onLoading = { loadings++ }) {
            delay(LOADING_DELAY_MS - 1)
            RESULT
        }
        advanceUntilIdle()

        // Then
        assertEquals(RESULT, result)
        assertEquals(0, loadings)
    }

    @Test
    fun `GIVEN a slow block WHEN it runs THEN loading once, after 150 ms`() = runTest {
        // Given
        val job = launch {
            withDelayedLoading(onLoading = { loadings++ }) { delay(SLOW_MS) }
        }

        // When: just before the delay, just after it, and at the end
        advanceTimeBy(LOADING_DELAY_MS - 1)
        runCurrent()
        val beforeDelay = loadings
        advanceTimeBy(2)
        runCurrent()
        val afterDelay = loadings
        advanceUntilIdle()

        // Then
        assertEquals(listOf(0, 1, 1), listOf(beforeDelay, afterDelay, loadings))
        assertTrue(job.isCompleted)
    }

    @Test
    fun `GIVEN a block canceled before 150 ms WHEN time passes THEN no loading`() = runTest {
        // Given
        val job = launch {
            withDelayedLoading(onLoading = { loadings++ }) { delay(SLOW_MS) }
        }
        advanceTimeBy(LOADING_DELAY_MS / 2)

        // When
        job.cancel()
        advanceUntilIdle()

        // Then
        assertEquals(0, loadings)
    }

    @Test
    fun `GIVEN the shared delay WHEN read THEN it is 150 ms`() {
        // Then: pinned here, so changing it is a deliberate, reviewed decision.
        assertEquals(EXPECTED_DELAY_MS, LOADING_DELAY_MS)
    }

    @Test
    fun `GIVEN a block that fails before 150 ms WHEN time passes THEN the error and no loading`() =
        runTest {
            // When
            val error = assertFailsWith<IllegalStateException> {
                withDelayedLoading(onLoading = { loadings++ }) {
                    delay(LOADING_DELAY_MS / 2)
                    error(FAILURE)
                }
            }
            advanceUntilIdle()

            // Then
            assertEquals(FAILURE, error.message)
            assertEquals(0, loadings)
        }

    private companion object {
        const val EXPECTED_DELAY_MS = 150L
        const val FAILURE = "boom"
        const val RESULT = "shows"
        const val SLOW_MS = 1_000L
    }
}
