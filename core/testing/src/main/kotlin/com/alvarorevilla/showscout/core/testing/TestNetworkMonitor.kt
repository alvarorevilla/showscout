package com.alvarorevilla.showscout.core.testing

import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/** Connectivity set by the test: a `StateFlow`, so it never repeats a value, like the real one. */
class TestNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    private val state = MutableStateFlow(online)

    override val isOnline: Flow<Boolean> = state

    fun setOnline(online: Boolean) {
        state.value = online
    }

    /**
     * Offline then online: one reconnection. The offline value is delivered first ([runCurrent]),
     * so collectors see a return to online, not a repeated value.
     */
    @OptIn(ExperimentalCoroutinesApi::class) // runCurrent
    fun reconnect(scope: TestScope) {
        setOnline(false)
        scope.runCurrent()
        setOnline(true)
    }
}
