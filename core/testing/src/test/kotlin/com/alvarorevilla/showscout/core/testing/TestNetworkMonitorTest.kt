package com.alvarorevilla.showscout.core.testing

import app.cash.turbine.test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A3: emits every change, starting with the initial state, and never repeats a value. */
class TestNetworkMonitorTest {

    @Test
    fun `GIVEN a monitor online WHEN offline, offline again, then online THEN emits online, offline, online`() =
        runTest {
            // Given
            val monitor = TestNetworkMonitor(online = true)

            monitor.isOnline.test {
                assertTrue(awaitItem())

                // When
                monitor.setOnline(false)
                monitor.setOnline(false)
                monitor.setOnline(true)

                // Then
                assertFalse(awaitItem())
                assertTrue(awaitItem())
                expectNoEvents()
            }
        }
}
