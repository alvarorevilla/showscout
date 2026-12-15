package com.alvarorevilla.showscout.core.testing

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Only a cancellation is recorded, and every outcome still reaches the caller. */
class RecordingCancellationTest {

    @Test
    fun `GIVEN a waiting block WHEN its coroutine is cancelled THEN recorded and rethrown`() =
        runTest {
            // Given
            var cancelled = false
            var thrown: Throwable? = null
            val job = launch {
                try {
                    recordingCancellation(onCancelled = { cancelled = true }) { delay(WAIT_MS) }
                } catch (e: CancellationException) {
                    thrown = e
                    throw e
                }
            }
            runCurrent()

            // When
            job.cancel()
            advanceUntilIdle()

            // Then
            assertTrue(cancelled)
            assertTrue(thrown is CancellationException)
        }

    @Test
    fun `GIVEN a block WHEN it returns THEN not recorded and its value is returned`() = runTest {
        // Given
        var cancelled = false

        // When
        val value = recordingCancellation(onCancelled = { cancelled = true }) { VALUE }

        // Then
        assertEquals(VALUE, value)
        assertFalse(cancelled)
    }

    @Test
    fun `GIVEN a block WHEN it fails with another exception THEN not recorded and rethrown`() =
        runTest {
            // Given
            var cancelled = false

            // When
            val failure = assertFailsWith<IllegalStateException> {
                recordingCancellation(onCancelled = { cancelled = true }) {
                    throw IllegalStateException(FAILURE)
                }
            }

            // Then
            assertEquals(FAILURE, failure.message)
            assertFalse(cancelled)
        }

    private companion object {
        const val WAIT_MS = 1_000L
        const val VALUE = "answer"
        const val FAILURE = "not a cancellation"
    }
}
