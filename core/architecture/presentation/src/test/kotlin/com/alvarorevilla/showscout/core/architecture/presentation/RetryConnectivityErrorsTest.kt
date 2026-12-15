package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.testing.reconnect
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Only an error a reconnection can fix is retried, once per reconnection, while observed: one on
 * screen at the reconnection, or the outcome of the load in flight across it. Content that settles
 * otherwise, or another load started before that outcome, drops the retry, so a later error that
 * happens while online is never repeated.
 */
class RetryConnectivityErrorsTest {

    private val monitor = TestNetworkMonitor(online = true)
    private val visibleContent = MutableStateFlow<Content>(Content.Loading(FIRST_REQUEST))
    private var retries = 0

    private fun TestScope.observe(returning: Boolean = false) {
        backgroundScope.launch {
            monitor.retryConnectivityErrors(
                returning = returning,
                visibleContent = visibleContent,
                errorOf = { content -> (content as? Content.Failed)?.error },
                loadInFlight = { content -> (content as? Content.Loading)?.request },
                retry = { retries++ }
            )
        }
        runCurrent()
    }

    private fun TestScope.show(content: Content) {
        visibleContent.value = content
        runCurrent()
    }

    @Test
    fun `GIVEN a network error WHEN back online THEN one retry`() = runTest {
        // Given
        visibleContent.value = Content.Failed(DataError.Network)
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
        visibleContent.value = Content.Failed(DataError.Server(SERVER_ERROR))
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
        visibleContent.value = Content.Results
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
            visibleContent.value = Content.Failed(DataError.Network)

            // When
            observe(returning = true)

            // Then
            assertEquals(1, retries)
        }

    @Test
    fun `GIVEN a reconnection during a request WHEN its network error lands THEN one retry`() =
        runTest {
            // Given
            observe()
            reconnect(monitor)
            runCurrent()

            // When
            show(Content.Failed(DataError.Network))

            // Then
            assertEquals(1, retries)
        }

    @Test
    fun `GIVEN a reconnection during a request WHEN a server error lands THEN no retry`() =
        runTest {
            // Given
            observe()
            reconnect(monitor)
            runCurrent()

            // When
            show(Content.Failed(DataError.Server(SERVER_ERROR)))

            // Then
            assertEquals(0, retries)
        }

    @Test
    fun `GIVEN a reconnection then results WHEN a later network error lands online THEN none`() =
        runTest {
            // Given: a reconnection, then the content settles with results
            observe()
            reconnect(monitor)
            runCurrent()
            show(Content.Results)

            // When: a later request fails with a connectivity error, still online
            show(Content.Loading(SECOND_REQUEST))
            show(Content.Failed(DataError.Network))

            // Then
            assertEquals(0, retries)
        }

    @Test
    fun `GIVEN a return online to results WHEN a later network error lands online THEN none`() =
        runTest {
            // Given
            visibleContent.value = Content.Results
            observe(returning = true)

            // When
            show(Content.Loading(SECOND_REQUEST))
            show(Content.Failed(DataError.Network))

            // Then
            assertEquals(0, retries)
        }

    @Test
    fun `GIVEN a request across a reconnection WHEN another request fails online THEN none`() =
        runTest {
            // Given: a request in flight across a reconnection
            observe()
            reconnect(monitor)
            runCurrent()

            // When: another request replaces it and fails with a connectivity error, still online
            show(Content.Loading(SECOND_REQUEST))
            show(Content.Failed(DataError.Network))

            // Then: the retry belonged to the request in flight at the reconnection only
            assertEquals(0, retries)
        }

    /** What a screen shows, reduced to what the retry reads. */
    private sealed interface Content {
        data class Loading(val request: String) : Content

        data object Results : Content

        data class Failed(val error: DataError) : Content
    }

    private companion object {
        const val SERVER_ERROR = 503
        const val FIRST_REQUEST = "first"
        const val SECOND_REQUEST = "second"
    }
}
