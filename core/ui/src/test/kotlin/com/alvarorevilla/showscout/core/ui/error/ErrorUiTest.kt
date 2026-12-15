package com.alvarorevilla.showscout.core.ui.error

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.R
import kotlin.test.assertEquals
import org.junit.Test

/** Each error has one message and the only recovery that can work. */
class ErrorUiTest {

    @Test
    fun `GIVEN each error WHEN mapped THEN RetryWhenOnline exactly for connectivity errors`() {
        // Given
        val errors = listOf(
            DataError.Network,
            DataError.Timeout,
            DataError.RateLimited,
            DataError.Server(SERVER_ERROR),
            DataError.NotFound,
            DataError.Unknown
        )

        // When
        val offline = errors.map { error -> error.toErrorUi().recovery == Recovery.RetryWhenOnline }

        // Then: the screen offers what the domain rule decides, never its own rule
        assertEquals(errors.map(DataError::isConnectivity), offline)
    }

    @Test
    fun `GIVEN a network error WHEN mapped THEN retry, also when back online`() {
        // When
        val error = DataError.Network.toErrorUi()

        // Then
        assertEquals(ErrorUi(R.string.error_network, Recovery.RetryWhenOnline), error)
    }

    @Test
    fun `GIVEN rate limiting WHEN mapped THEN retry`() {
        // When
        val error = DataError.RateLimited.toErrorUi()

        // Then
        assertEquals(ErrorUi(R.string.error_rate_limited, Recovery.Retry), error)
    }

    @Test
    fun `GIVEN any server error code WHEN mapped THEN the server message and retry`() {
        // When
        val errors = listOf(SERVER_ERROR, UNAVAILABLE).map { DataError.Server(it).toErrorUi() }

        // Then
        assertEquals(List(errors.size) { ErrorUi(R.string.error_server, Recovery.Retry) }, errors)
    }

    @Test
    fun `GIVEN a timeout WHEN mapped THEN the server message and retry, not the offline one`() {
        // When: the phone is online, so waiting for a reconnection would never retry
        val error = DataError.Timeout.toErrorUi()

        // Then
        assertEquals(ErrorUi(R.string.error_server, Recovery.Retry), error)
    }

    @Test
    fun `GIVEN not found WHEN mapped THEN go back, never a retry that cannot succeed`() {
        // When
        val error = DataError.NotFound.toErrorUi()

        // Then
        assertEquals(ErrorUi(R.string.error_not_found, Recovery.GoBack), error)
    }

    @Test
    fun `GIVEN an unknown error WHEN mapped THEN retry`() {
        // When
        val error = DataError.Unknown.toErrorUi()

        // Then
        assertEquals(ErrorUi(R.string.error_unknown, Recovery.Retry), error)
    }

    private companion object {
        const val SERVER_ERROR = 500
        const val UNAVAILABLE = 503
    }
}
