package com.alvarorevilla.showscout.core.architecture.domain.error

import kotlin.test.assertEquals
import org.junit.Test

/** Which errors a reconnection can fix: the rule behind the automatic retry when online. */
class DataErrorTest {

    @Test
    fun `GIVEN each error WHEN asked whether it is a connectivity error THEN only Network is`() {
        // Given: a timeout is not one: the phone is online, so a reconnection never comes
        val errors = listOf(
            DataError.Network,
            DataError.Timeout,
            DataError.RateLimited,
            DataError.Server(SERVER_ERROR),
            DataError.NotFound,
            DataError.Unknown
        )

        // When
        val connectivity = errors.map(DataError::isConnectivity)

        // Then
        assertEquals(listOf(true, false, false, false, false, false), connectivity)
    }

    private companion object {
        const val SERVER_ERROR = 500
    }
}
