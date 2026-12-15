package com.alvarorevilla.showscout.core.testing

import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/**
 * Connectivity controlled by the test. Backed by a `StateFlow`, so it starts with [online],
 * emits only changes and never repeats a value, like the real monitor.
 */
public class TestNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val state = MutableStateFlow(online)

    override val isOnline: Flow<Boolean> = state

    /** Simulates the device going online or offline. */
    public fun setOnline(online: Boolean) {
        state.value = online
    }

    /**
     * The device goes offline and comes back: one reconnection. The offline value is delivered
     * first ([runCurrent] on [scope]), so collectors see a return to online, not a repeated value.
     * A member, not a `TestScope` extension: only a test monitor can reconnect.
     */
    @OptIn(ExperimentalCoroutinesApi::class) // runCurrent
    public fun reconnect(scope: TestScope) {
        setOnline(false)
        scope.runCurrent()
        setOnline(true)
    }
}
