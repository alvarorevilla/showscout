package com.alvarorevilla.showscout.core.ui.error

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.R
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

/** Spec A1: each error has one message and the only recovery that can work. */
class ErrorUiTest {

    @Test
    fun `GIVEN each recovery WHEN asked about coming back online THEN only RetryWhenOnline retries`() {
        // The one retry-when-online rule both ViewModels use.
        assertTrue(ErrorUi(R.string.error_network, Recovery.RetryWhenOnline).retriesWhenOnline)
        assertFalse(ErrorUi(R.string.error_server, Recovery.Retry).retriesWhenOnline)
        assertFalse(ErrorUi(R.string.error_not_found, Recovery.GoBack).retriesWhenOnline)
    }

    @Test
    fun `GIVEN a network error WHEN mapped THEN retry, also when back online`() {
        assertEquals(
            ErrorUi(R.string.error_network, Recovery.RetryWhenOnline),
            DataError.Network.toErrorUi()
        )
    }

    @Test
    fun `GIVEN rate limiting WHEN mapped THEN retry`() {
        assertEquals(
            ErrorUi(R.string.error_rate_limited, Recovery.Retry),
            DataError.RateLimited.toErrorUi()
        )
    }

    @Test
    fun `GIVEN any server error code WHEN mapped THEN the server message and retry`() {
        assertEquals(
            ErrorUi(R.string.error_server, Recovery.Retry),
            DataError.Server(SERVER_ERROR).toErrorUi()
        )
        assertEquals(
            ErrorUi(R.string.error_server, Recovery.Retry),
            DataError.Server(UNAVAILABLE).toErrorUi()
        )
    }

    @Test
    fun `GIVEN not found WHEN mapped THEN go back, never a retry that cannot succeed`() {
        assertEquals(
            ErrorUi(R.string.error_not_found, Recovery.GoBack),
            DataError.NotFound.toErrorUi()
        )
    }

    @Test
    fun `GIVEN an unknown error WHEN mapped THEN retry`() {
        assertEquals(ErrorUi(R.string.error_unknown, Recovery.Retry), DataError.Unknown.toErrorUi())
    }

    private companion object {
        const val SERVER_ERROR = 500
        const val UNAVAILABLE = 503
    }
}
