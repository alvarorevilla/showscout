package com.alvarorevilla.showscout.core.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/**
 * Records every value of [states] for the rest of the test, collecting at once ([runCurrent]) so
 * the ViewModel listens before the test sends events.
 */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
fun <T> TestScope.collectStates(states: Flow<T>): List<T> {
    val recorded = mutableListOf<T>()
    backgroundScope.launch { states.collect { recorded += it } }
    runCurrent()
    return recorded
}

/** Like the other [collectStates], recording only the part of each state that [select] reads. */
fun <T, R> TestScope.collectStates(states: Flow<T>, select: (T) -> R): List<R> =
    collectStates(states.map(select))
