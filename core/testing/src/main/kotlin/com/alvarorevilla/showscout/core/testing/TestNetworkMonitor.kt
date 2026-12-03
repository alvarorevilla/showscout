package com.alvarorevilla.showscout.core.testing

import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Connectivity controlled by the test. Backed by a `StateFlow`, so it starts with [online],
 * emits only changes and never repeats a value, like the real monitor.
 */
class TestNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val state = MutableStateFlow(online)

    override val isOnline: Flow<Boolean> = state

    /** Simulates the device going online or offline. */
    fun setOnline(online: Boolean) {
        state.value = online
    }
}
