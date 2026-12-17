package com.alvarorevilla.showscout.core.architecture.presentation.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Long enough to survive a rotation without restarting the screen's work. */
private const val STOP_TIMEOUT_MS = 5_000L

/**
 * MVI base: user events [E] in through [onEvent], results [R] through the pure [reduce] into the
 * state [S], one-off effects [F] out. See decisions "Internal results" and "Observed work".
 */
abstract class BaseMviViewModel<S, E, R, F>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)

    /** For [whileObserved]: collecting [state] there would count as an observer of its own. */
    protected val reducedState: StateFlow<S> = _state.asStateFlow()
    private var initialized = false

    private var observedBefore = false

    /** Starts the screen on first collection; [whileObserved] runs inside, with its lifetime. */
    val state: StateFlow<S> = merge(
        _state.onStart {
            if (!initialized) {
                initialized = true
                onInitialize()
            }
        },
        flow<Nothing> {
            val isReturning = observedBefore
            observedBefore = true
            whileObserved(isReturning)
        }
    ).stateWhileObserved(initialState)

    // Unlimited, so sending never suspends or drops.
    private val _effect = Channel<F>(Channel.UNLIMITED)

    /** Each effect once, in order, kept while nobody collects. One collector: the route. */
    val effect: Flow<F> = _effect.receiveAsFlow()

    protected val currentState: S
        get() = _state.value

    abstract fun onEvent(event: E)

    /** Pure: no I/O and no coroutines. */
    protected abstract fun reduce(state: S, result: R): S

    /** Runs once, on the first collection of [state]; use it instead of `init {}`. */
    protected open fun onInitialize(): Unit = Unit

    /**
     * Work only while the screen is observed: canceled 5 s after the last observer leaves, run
     * again for the next one, with [isReturning] true. Overriders suspend while the work runs and
     * launch only inside `coroutineScope`.
     */
    protected open suspend fun whileObserved(isReturning: Boolean): Unit = Unit

    /** [this] as a `StateFlow` with the same lifetime as [state]. */
    private fun <T> Flow<T>.stateWhileObserved(initialValue: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialValue)

    protected fun dispatch(result: R): Unit = _state.update { reduce(it, result) }

    protected fun sendEffect(effect: F) {
        _effect.trySend(effect)
    }
}
