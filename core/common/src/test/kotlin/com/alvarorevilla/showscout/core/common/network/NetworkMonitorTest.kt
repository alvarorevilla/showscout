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
 * once for a screen the user returns to. Each reconnection allows one retry: at once if the visible
 * content waits for the network, else for the first such content that shows while still online.
 */
class NetworkMonitorTest {

    private val online = MutableStateFlow(true)
    private val waiting = MutableStateFlow(true)
    private val monitor = object : NetworkMonitor {
        override val isOnline: Flow<Boolean> = online
    }

    @Test
    fun `GIVEN online WHEN observation starts THEN no retry`() = runTest {
        // When
        var retries = 0
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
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
            monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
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
            monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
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
                monitor.retryWhenOnline(returning = true, waitsForNetwork = waiting) { retries++ }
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
        waiting.value = false
        var retries = 0

        // When
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = true, waitsForNetwork = waiting) { retries++ }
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
            monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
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
            monitor.retryWhenOnline(returning = true, waitsForNetwork = waiting) { retries++ }
        }
        runCurrent()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN nothing to retry WHEN the device reconnects THEN no retry`() = runTest {
        // Given: observed, and the visible content is not an error that waits for the network
        waiting.value = false
        var retries = 0
        backgroundScope.launch {
            monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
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

    @Test
    fun `GIVEN a reconnection with nothing waiting WHEN an error that waits shows THEN one retry`() =
        runTest {
            // Given: a request in flight (nothing waits yet) across a reconnection
            waiting.value = false
            var retries = 0
            backgroundScope.launch {
                monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
            }
            runCurrent()
            online.value = false
            runCurrent()
            online.value = true
            runCurrent()

            // When: its error lands, still online
            waiting.value = true
            runCurrent()

            // Then
            assertEquals(1, retries)
        }

    @Test
    fun `GIVEN a retry failing again online WHEN its error shows THEN none until reconnected`() =
        runTest {
            // Given: one reconnection, used by the error that waits
            var retries = 0
            backgroundScope.launch {
                monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
            }
            runCurrent()
            online.value = false
            runCurrent()
            online.value = true
            runCurrent()

            // When: the retry runs (nothing waits) and fails the same way, still online
            waiting.value = false
            runCurrent()
            waiting.value = true
            runCurrent()
            val retriesWhileOnline = retries
            online.value = false
            runCurrent()
            online.value = true
            runCurrent()

            // Then: no loop while online; the next reconnection retries again
            assertEquals(1, retriesWhileOnline)
            assertEquals(2, retries)
        }

    @Test
    fun `GIVEN a reconnection then offline again WHEN an error that waits shows THEN no retry`() =
        runTest {
            // Given
            waiting.value = false
            var retries = 0
            backgroundScope.launch {
                monitor.retryWhenOnline(returning = false, waitsForNetwork = waiting) { retries++ }
            }
            runCurrent()
            online.value = false
            runCurrent()
            online.value = true
            runCurrent()
            online.value = false
            runCurrent()

            // When: the error lands while offline
            waiting.value = true
            runCurrent()

            // Then: it waits for the coming reconnection
            assertEquals(0, retries)
        }
}
