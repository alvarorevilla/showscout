package com.alvarorevilla.showscout.core.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/**
 * Collects [states] for the rest of the test and records every value, as a screen observing a
 * ViewModel does. The collector runs at once ([runCurrent]), so the ViewModel is started and
 * listening before the test sends events (an event sent with nobody listening can be dropped).
 * One helper for every ViewModel test. *Rejected:* a copy per test class, which drifted.
 */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
public fun <T> TestScope.collectStates(states: Flow<T>): List<T> {
    val recorded = mutableListOf<T>()
    backgroundScope.launch { states.collect { recorded += it } }
    runCurrent()
    return recorded
}

/** Like the other [collectStates], recording only the part of each state that [select] reads. */
public fun <T, R> TestScope.collectStates(states: Flow<T>, select: (T) -> R): List<R> =
    collectStates(states.map(select))
