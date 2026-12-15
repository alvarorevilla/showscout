package com.alvarorevilla.showscout.core.common.network

import com.alvarorevilla.showscout.core.common.network.ContentStatus.Loading
import com.alvarorevilla.showscout.core.common.network.ContentStatus.Settled
import com.alvarorevilla.showscout.core.common.network.ContentStatus.WaitingForNetwork
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Only a return to online retries; the current state when observation starts does not, except
 * once for a screen the user returns to with a connectivity error on it. A reconnection retries at
 * once if the content waits for the network; if a load is in flight then, only that load's outcome
 * may use the retry, and any other content, another load included, drops it.
 */
class NetworkMonitorTest {

    private val online = MutableStateFlow(true)
    private val content = MutableStateFlow<ContentStatus>(WaitingForNetwork)
    private val monitor = object : NetworkMonitor {
        override val isOnline: Flow<Boolean> = online
    }
    private var retries = 0

    private fun TestScope.observe(isReturning: Boolean = false) {
        backgroundScope.launch {
            monitor.retryWhenOnline(isReturning = isReturning, content = content) { retries++ }
        }
        runCurrent()
    }

    private fun TestScope.reconnect() {
        online.value = false
        runCurrent()
        online.value = true
        runCurrent()
    }

    private fun TestScope.show(status: ContentStatus) {
        content.value = status
        runCurrent()
    }

    @Test
    fun `GIVEN online WHEN observation starts THEN no retry`() = runTest {
        // When
        observe()

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN online WHEN offline then online again THEN one retry`() = runTest {
        // Given
        observe()

        // When
        reconnect()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN offline at start WHEN online THEN one retry`() = runTest {
        // Given
        online.value = false
        observe()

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

            // When
            observe(isReturning = true)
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
        content.value = Settled

        // When
        observe(isReturning = true)

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN a return online with an error to retry WHEN observed THEN one retry`() = runTest {
        // When
        observe(isReturning = true)

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN a return online with results WHEN a later error waits online THEN no retry`() =
        runTest {
            // Given: back on a screen with results, never offline
            content.value = Settled
            observe(isReturning = true)

            // When: a later load fails with a connectivity error, still online
            show(Loading(FIRST_LOAD))
            show(WaitingForNetwork)

            // Then: that error happened while online; a return is no reconnection for it
            assertEquals(0, retries)
        }

    @Test
    fun `GIVEN a return online during a load WHEN its error waits online THEN no retry`() =
        runTest {
            // Given
            content.value = Loading(FIRST_LOAD)
            observe(isReturning = true)

            // When
            show(WaitingForNetwork)

            // Then: only an error already on screen is caught up on a return
            assertEquals(0, retries)
        }

    @Test
    fun `GIVEN nothing to retry WHEN the device reconnects THEN no retry`() = runTest {
        // Given: the visible content is settled and does not wait for the network
        content.value = Settled
        observe()

        // When
        reconnect()

        // Then
        assertEquals(0, retries)
    }

    @Test
    fun `GIVEN a reconnection with settled content WHEN a later error waits online THEN none`() =
        runTest {
            // Given: results on screen across a reconnection
            content.value = Settled
            observe()
            reconnect()

            // When: minutes later a new load fails with a connectivity error, still online
            show(Loading(FIRST_LOAD))
            show(WaitingForNetwork)

            // Then
            assertEquals(0, retries)
        }

    @Test
    fun `GIVEN a load across a reconnection WHEN its error waits online THEN one retry`() =
        runTest {
            // Given: a request in flight across a reconnection
            content.value = Loading(FIRST_LOAD)
            observe()
            reconnect()

            // When: its error lands, still online
            show(WaitingForNetwork)

            // Then
            assertEquals(1, retries)
        }

    @Test
    fun `GIVEN a load across a reconnection that succeeds WHEN a later error waits THEN none`() =
        runTest {
            // Given: the load in flight at the reconnection settles with its results
            content.value = Loading(FIRST_LOAD)
            observe()
            reconnect()
            show(Settled)

            // When: a later load fails with a connectivity error, still online
            show(Loading(FIRST_LOAD))
            show(WaitingForNetwork)

            // Then: the retry belonged to the first load's outcome only
            assertEquals(0, retries)
        }

    @Test
    fun `GIVEN a retry failing again online WHEN its error shows THEN none until reconnected`() =
        runTest {
            // Given: one reconnection, used by the error that waits
            observe()
            reconnect()

            // When: the retry runs and fails the same way, still online
            show(Loading(FIRST_LOAD))
            show(WaitingForNetwork)
            val retriesWhileOnline = retries
            reconnect()

            // Then: no loop while online; the next reconnection retries again
            assertEquals(1, retriesWhileOnline)
            assertEquals(2, retries)
        }

    @Test
    fun `GIVEN a load across a reconnection then offline WHEN its error waits THEN no retry`() =
        runTest {
            // Given
            content.value = Loading(FIRST_LOAD)
            observe()
            reconnect()
            online.value = false
            runCurrent()

            // When: the error lands while offline
            show(WaitingForNetwork)
            val retriesWhileOffline = retries
            online.value = true
            runCurrent()

            // Then: it waits for the coming reconnection, which retries it at once
            assertEquals(0, retriesWhileOffline)
            assertEquals(1, retries)
        }

    @Test
    fun `GIVEN a load across a reconnection WHEN another load fails online THEN no retry`() =
        runTest {
            // Given: a request in flight across a reconnection
            content.value = Loading(FIRST_LOAD)
            observe()
            reconnect()

            // When: another load replaces it before its outcome, and fails still online
            show(Loading(SECOND_LOAD))
            show(WaitingForNetwork)

            // Then: the retry belonged to the load in flight at the reconnection only
            assertEquals(0, retries)
        }

    private companion object {
        /** Two loads told apart by their identity: a retry belongs to one of them only. */
        const val FIRST_LOAD = "first"
        const val SECOND_LOAD = "second"
    }
}
