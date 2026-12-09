package com.alvarorevilla.showscout.core.common.network

import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A2: only a return to online counts; the current state when collection starts does not. */
class NetworkMonitorTest {

    private val online = MutableStateFlow(true)
    private val monitor = object : NetworkMonitor {
        override val isOnline: Flow<Boolean> = online
    }

    @Test
    fun `GIVEN online WHEN collection starts THEN no reconnection`() = runTest {
        // When
        val reconnections = mutableListOf<Unit>()
        backgroundScope.launch { monitor.reconnections().collect { reconnections += it } }
        runCurrent()

        // Then
        assertEquals(emptyList(), reconnections)
    }

    @Test
    fun `GIVEN online WHEN offline then online again THEN one reconnection`() = runTest {
        // Given
        val reconnections = mutableListOf<Unit>()
        backgroundScope.launch { monitor.reconnections().collect { reconnections += it } }
        runCurrent()

        // When
        online.value = false
        runCurrent()
        online.value = true
        runCurrent()

        // Then
        assertEquals(listOf(Unit), reconnections)
    }

    @Test
    fun `GIVEN offline at start WHEN online THEN one reconnection`() = runTest {
        // Given
        online.value = false
        val reconnections = mutableListOf<Unit>()
        backgroundScope.launch { monitor.reconnections().collect { reconnections += it } }
        runCurrent()

        // When
        online.value = true
        runCurrent()

        // Then
        assertEquals(listOf(Unit), reconnections)
    }
}
