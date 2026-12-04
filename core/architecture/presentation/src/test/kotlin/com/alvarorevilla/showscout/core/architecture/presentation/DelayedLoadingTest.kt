package com.alvarorevilla.showscout.core.architecture.presentation

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A3: the skeleton appears only for slow answers, once, and never after the work ends. */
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

        // When / Then
        advanceTimeBy(LOADING_DELAY_MS - 1)
        runCurrent()
        assertEquals(0, loadings)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, loadings)
        advanceUntilIdle()
        assertEquals(1, loadings)
        assertTrue(job.isCompleted)
    }

    @Test
    fun `GIVEN a block cancelled before 150 ms WHEN time passes THEN no loading`() = runTest {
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

    private companion object {
        const val RESULT = "shows"
        const val SLOW_MS = 1_000L
    }
}
