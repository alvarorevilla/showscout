package com.alvarorevilla.showscout.core.common.network

import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Only a return to online retries; the current state when observation starts does not, except
 * once for a screen the user returns to.
 */
class NetworkMonitorTest {

    private val online = MutableStateFlow(true)
    private val monitor = object : NetworkMonitor {
        override val isOnline: Flow<Boolean> = online
    }

    @Test
    fun `GIVEN online WHEN observation starts THEN no retry`() = runTest {
        // When
        var retries = 0
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = false, shouldRetry = { true }) { retries++ }
        }
        runCurrent()

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN online WHEN offline then online again THEN one retry`() = runTest {
        // Given
        var retries = 0
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = false, shouldRetry = { true }) { retries++ }
        }
        runCurrent()

        // When
        online.value = false
        runCurrent()
        online.value = true
        runCurrent()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN offline at start WHEN online THEN one retry`() = runTest {
        // Given
        online.value = false
        var retries = 0
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = false, shouldRetry = { true }) { retries++ }
        }
        runCurrent()

        // When
        online.value = true
        runCurrent()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN a return while offline WHEN observed THEN no retry until a reconnection`() =
        runTest {
            // Given
            online.value = false
            var retries = 0

            // When
            backgroundScope.launch {
                monitor.retryWhenOnline(returning = true, shouldRetry = { true }) { retries++ }
            }
            runCurrent()
            val retriesWhileOffline = retries
            online.value = true
            runCurrent()

            // Then
            assertEquals(0, retriesWhileOffline)
            assertEquals(1, retries)
        }

    @Test
    fun `GIVEN a return online with nothing to retry WHEN observed THEN no retry`() = runTest {
        // Given
        var retries = 0

        // When
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = true, shouldRetry = { false }) { retries++ }
        }
        runCurrent()

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN the first observation online WHEN observed THEN no retry`() = runTest {
        // Given
        var retries = 0

        // When
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = false, shouldRetry = { true }) { retries++ }
        }
        runCurrent()

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN a return online with an error to retry WHEN observed THEN one retry`() = runTest {
        // Given
        var retries = 0

        // When
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = true, shouldRetry = { true }) { retries++ }
        }
        runCurrent()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN nothing to retry WHEN the device reconnects THEN no retry`() = runTest {
        // Given: observed, and the visible content is not an error that waits for the network
        var retries = 0
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = false, shouldRetry = { false }) { retries++ }
        }
        runCurrent()

        // When
        online.value = false
        runCurrent()
        online.value = true
        runCurrent()

        // Then
        assertEquals(0, retries)
    }
}
