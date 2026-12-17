package com.alvarorevilla.showscout.core.network.monitor

import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.presentation.connectivity.retryConnectivityErrors
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.testing.RecordingLogger
import io.mockk.every
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities

/** Callbacks fired by hand over stale system state: the monitor trusts the callback arguments. */
@RunWith(AndroidJUnit4::class)
class ConnectivityManagerNetworkMonitorTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val logger = RecordingLogger()

    /** Unconfined on the test scheduler, so a fired callback reaches collectors at once. */
    private val TestScope.monitor: ConnectivityManagerNetworkMonitor
        get() = ConnectivityManagerNetworkMonitor(
            context,
            logger,
            backgroundScope + UnconfinedTestDispatcher(testScheduler)
        )
    private val wifi: Network = ShadowNetwork.newInstance(WIFI_ID)
    private val mobile: Network = ShadowNetwork.newInstance(MOBILE_ID)

    @Test
    fun `GIVEN no validated network WHEN collecting THEN offline`() = runTest {
        // Given
        setActiveNetworkValidated(false)

        // When
        monitor.isOnline.test {
            // Then
            assertFalse(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `GIVEN offline collection WHEN a validated network appears THEN online`() = runTest {
        // Given
        setActiveNetworkValidated(false)

        monitor.isOnline.test {
            assertFalse(awaitItem())

            // When
            callbacks().forEach { it.onAvailable(wifi) }
            callbacks().forEach { it.onCapabilitiesChanged(wifi, capabilities(validated = true)) }

            // Then
            assertTrue(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `GIVEN online on a validated network WHEN it is lost THEN offline`() = runTest {
        // Given
        setActiveNetworkValidated(false)

        monitor.isOnline.test {
            assertFalse(awaitItem())
            callbacks().forEach { it.onAvailable(wifi) }
            callbacks().forEach { it.onCapabilitiesChanged(wifi, capabilities(validated = true)) }
            assertTrue(awaitItem())

            // When: the system still reports the old network as active (stale state)
            setActiveNetworkValidated(true)
            callbacks().forEach { it.onLost(wifi) }

            // Then
            assertFalse(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `GIVEN the default moved from Wi-Fi to mobile WHEN mobile is lost THEN offline`() =
        runTest {
            // Given: Android sends no onLost for the Wi-Fi it is no longer the default for
            setActiveNetworkValidated(false)
            monitor.isOnline.test {
                assertFalse(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = true))
                }
                assertTrue(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(mobile, capabilities(validated = true))
                }

                // When
                callbacks().forEach { it.onLost(mobile) }

                // Then
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `GIVEN offline after a switch WHEN a validated default network comes THEN online`() =
        runTest {
            // Given
            setActiveNetworkValidated(false)
            monitor.isOnline.test {
                assertFalse(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = true))
                }
                assertTrue(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(mobile, capabilities(validated = true))
                }
                callbacks().forEach { it.onLost(mobile) }
                assertFalse(awaitItem())

                // When
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = true))
                }

                // Then
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `GIVEN online on mobile WHEN a former default network is lost THEN still online`() =
        runTest {
            // Given
            setActiveNetworkValidated(false)
            monitor.isOnline.test {
                assertFalse(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = true))
                }
                assertTrue(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(mobile, capabilities(validated = true))
                }

                // When
                callbacks().forEach { it.onLost(wifi) }

                // Then
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `GIVEN a network behind a captive portal WHEN it becomes validated THEN online`() =
        runTest {
            // Given
            setActiveNetworkValidated(false)

            monitor.isOnline.test {
                assertFalse(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = false))
                }

                // When: same network, validated after signing in to the portal
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = true))
                }

                // Then
                assertTrue(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `GIVEN a validated network WHEN the same network loses its validation THEN offline`() =
        runTest {
            // Given
            setActiveNetworkValidated(false)

            monitor.isOnline.test {
                assertFalse(awaitItem())
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = true))
                }
                assertTrue(awaitItem())

                // When: still the default network, but its internet access is gone
                callbacks().forEach {
                    it.onCapabilitiesChanged(wifi, capabilities(validated = false))
                }

                // Then
                assertFalse(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `GIVEN back online WHEN reported online again THEN nothing is emitted`() = runTest {
        // Given
        setActiveNetworkValidated(false)

        monitor.isOnline.test {
            assertFalse(awaitItem())
            callbacks().forEach { it.onCapabilitiesChanged(wifi, capabilities(validated = true)) }
            assertTrue(awaitItem())

            // When
            callbacks().forEach { it.onCapabilitiesChanged(wifi, capabilities(validated = true)) }

            // Then
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `GIVEN no ConnectivityManager WHEN collecting THEN online, then the flow ends`() = runTest {
        // Given
        val contextWithoutConnectivity = object : ContextWrapper(context) {
            override fun getSystemService(name: String): Any? =
                if (name == Context.CONNECTIVITY_SERVICE) null else super.getSystemService(name)
        }

        // When: the source the monitor shares
        validatedDefaultNetwork(contextWithoutConnectivity, logger).test {
            // Then: nothing can report a reconnection, so no screen may claim offline
            assertTrue(awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `GIVEN a failing registration WHEN collecting THEN it ends online, with a warning`() =
        runTest {
            // Given: some devices refuse the callback (too many registered, a denied permission)
            val failure = SecurityException(REGISTRATION_DENIED)
            val refusingManager = mockk<ConnectivityManager>(relaxed = true) {
                every { activeNetwork } returns null
                every {
                    registerDefaultNetworkCallback(any<ConnectivityManager.NetworkCallback>())
                } throws failure
            }
            val refusingContext = object : ContextWrapper(context) {
                override fun getSystemService(name: String): Any? =
                    if (name == Context.CONNECTIVITY_SERVICE) {
                        refusingManager
                    } else {
                        super.getSystemService(name)
                    }
            }

            // When: the source the monitor shares, collected to its end
            val values = validatedDefaultNetwork(refusingContext, logger).toList()

            // Then: online at the end (the seed may be conflated away)
            assertTrue(values.last())
            assertEquals(listOf(failure), logger.warnings.map { it.throwable })
        }

    @Test
    fun `GIVEN collection WHEN it stops THEN the callback is unregistered`() = runTest {
        // Given
        monitor.isOnline.test {
            awaitItem()
            assertTrue(callbacks().isNotEmpty())

            // When
            cancelAndIgnoreRemainingEvents()
        }

        // Then
        assertTrue(callbacks().isEmpty())
    }

    @Test
    fun `GIVEN two collectors WHEN both collect THEN one system callback`() = runTest {
        // Given: two screens observing the one monitor of the app
        val shared = monitor
        shared.isOnline.test {
            awaitItem()

            // When
            shared.isOnline.test {
                awaitItem()

                // Then
                assertEquals(1, callbacks().size)
                cancelAndIgnoreRemainingEvents()
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `GIVEN a refused callback WHEN collecting the monitor THEN it ends online, no crash`() =
        runTest {
            // Given
            val refusingManager = mockk<ConnectivityManager>(relaxed = true) {
                every { activeNetwork } returns null
                every {
                    registerDefaultNetworkCallback(any<ConnectivityManager.NetworkCallback>())
                } throws SecurityException(REGISTRATION_DENIED)
            }
            val refusingContext = object : ContextWrapper(context) {
                override fun getSystemService(name: String): Any? =
                    if (name == Context.CONNECTIVITY_SERVICE) {
                        refusingManager
                    } else {
                        super.getSystemService(name)
                    }
            }
            val refusing = ConnectivityManagerNetworkMonitor(
                refusingContext,
                logger,
                backgroundScope + UnconfinedTestDispatcher(testScheduler)
            )

            // When
            refusing.isOnline.test {
                // Then: online, so no screen promises a retry; it never throws
                assertTrue(expectMostRecentItem())
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `GIVEN a screen leaving WHEN another subscribes as sharing stops THEN no repeated value`() =
        runTest {
            // Given: the app scope on a queued dispatcher, so sharing stops a step later
            setActiveNetworkValidated(true)
            val shared = ConnectivityManagerNetworkMonitor(
                context,
                logger,
                backgroundScope + StandardTestDispatcher(testScheduler)
            )
            val first = backgroundScope.launch { shared.isOnline.collect {} }
            runCurrent()

            // When: the first collector leaves and the next arrives in the same instant
            first.cancel()
            val values = mutableListOf<Boolean>()
            backgroundScope.launch { shared.isOnline.collect { values += it } }
            runCurrent()

            // Then: one value; a repeated `true` would read as a reconnection
            assertEquals(listOf(true), values)
        }

    @Test
    fun `GIVEN a returning screen WHEN it subscribes while sharing stops THEN one retry`() =
        runTest {
            // Given: online, a screen observing, the app scope on a queued dispatcher
            setActiveNetworkValidated(true)
            val shared = ConnectivityManagerNetworkMonitor(
                context,
                logger,
                backgroundScope + StandardTestDispatcher(testScheduler)
            )
            val first = backgroundScope.launch {
                shared.retryNetworkError(isReturning = false) {}
            }
            runCurrent()
            var retries = 0

            // When: it leaves and comes back at once, with an error to retry
            first.cancel()
            backgroundScope.launch {
                shared.retryNetworkError(isReturning = true) { retries++ }
            }
            runCurrent()

            // Then: the one catch-up retry, not a second one from a restarted upstream's seed
            assertEquals(1, retries)
        }

    /** A screen whose only content is a network error, retried by the shared rule. */
    private suspend fun NetworkMonitor.retryNetworkError(isReturning: Boolean, retry: () -> Unit) =
        retryConnectivityErrors(
            isReturning = isReturning,
            visibleContent = flowOf(DataError.Network),
            errorOf = { error -> error },
            loadInFlight = { null },
            retry = retry
        )

    private fun callbacks() = shadowOf(connectivityManager).networkCallbacks

    private fun capabilities(validated: Boolean): NetworkCapabilities =
        ShadowNetworkCapabilities.newInstance().also { capabilities ->
            if (validated) {
                shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
        }

    /** The state `ConnectivityManager` reports when queried (read once, for the first value). */
    private fun setActiveNetworkValidated(validated: Boolean) {
        shadowOf(connectivityManager)
            .setNetworkCapabilities(connectivityManager.activeNetwork, capabilities(validated))
    }

    private companion object {
        const val WIFI_ID = 100
        const val MOBILE_ID = 101
        const val REGISTRATION_DENIED = "registration denied"
    }
}
