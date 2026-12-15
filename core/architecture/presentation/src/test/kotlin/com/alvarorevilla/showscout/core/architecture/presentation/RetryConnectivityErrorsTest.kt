package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.testing.reconnect
import kotlin.test.assertEquals
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Only an error a reconnection can fix is retried, once per reconnection, while observed. */
class RetryConnectivityErrorsTest {

    private val monitor = TestNetworkMonitor(online = true)
    private var visibleError: DataError? = null
    private var retries = 0

    private fun TestScope.observe(returning: Boolean = false) {
        backgroundScope.launch {
            monitor.retryConnectivityErrors(
                returning = returning,
                visibleError = { visibleError },
                retry = { retries++ }
            )
        }
        runCurrent()
    }

    @Test
    fun `GIVEN a network error WHEN back online THEN one retry`() = runTest {
        // Given
        visibleError = DataError.Network
        observe()

        // When
        reconnect(monitor)
        runCurrent()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN a server error WHEN back online THEN no retry`() = runTest {
        // Given
        visibleError = DataError.Server(SERVER_ERROR)
        observe()

        // When
        reconnect(monitor)
        runCurrent()

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN no error WHEN back online THEN no retry`() = runTest {
        // Given
        observe()

        // When
        reconnect(monitor)
        runCurrent()

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN a network error WHEN returning to the screen online THEN one retry at once`() =
        runTest {
            // Given
            visibleError = DataError.Network

            // When
            observe(returning = true)

            // Then
            assertEquals(1, retries)
        }

    private companion object {
        const val SERVER_ERROR = 503
    }
}
