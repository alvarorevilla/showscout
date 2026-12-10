package com.alvarorevilla.showscout.core.architecture.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Keeps the upstream alive this long after the UI stops observing (survives a rotation). */
private const val STOP_TIMEOUT_MS = 5_000L

/**
 * Base for MVI ViewModels: exposes [state] and [effect], applies results through a pure reducer,
 * and starts screen work lazily on first observation.
 *
 * What `WhileSubscribed` stops: only what is collected in the [state] upstream, that is the copy of
 * the state and [whileObserved], 5 s after the last observer leaves. What it does not stop: work
 * started from [onInitialize] or [onEvent] in `viewModelScope`, which runs until it ends, a newer
 * load cancels it, or the ViewModel is cleared.
 *
 * User events and results are two types: the UI holds [onEvent] and can only send what the user
 * did; results ([R]: loaded, failed, loading, and what a user event changes on screen) are produced
 * by the ViewModel's own work, applied with [dispatch] and read only by [reduce], the one place
 * that changes the state. The type, not a convention, keeps the screen from injecting a result,
 * and a ViewModel can keep its results `internal`, so no public signature carries domain types.
 * *Rejected:* one event type with results that the UI must not send by convention.
 *
 * @param S immutable screen state.
 * @param E user events: the only input the UI can send.
 * @param R results: what the ViewModel's work and the user's events change; only [reduce] reads them.
 * @param F one-off effects (navigation, transient messages).
 */
abstract class BaseMviViewModel<S, E, R, F>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    private var initialized = false

    /**
     * Starts the screen once when first observed (lazy, idempotent). Survives short re-subscriptions.
     * [whileObserved] is merged in, so it shares the upstream's lifetime; it never emits.
     */
    val state: StateFlow<S> = merge(
        _state.onStart {
            if (!initialized) {
                initialized = true
                onInitialize()
            }
        },
        flow<Nothing> { whileObserved() }
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialState)

    /** Unlimited so sending never suspends or drops; effects are few and the route drains them. */
    private val _effect = Channel<F>(Channel.UNLIMITED)

    /**
     * One-off effects, each delivered once, in order; kept while the UI is not collecting.
     * Exactly one collector is expected (the screen's route): with several, each effect would reach
     * only one of them.
     */
    val effect: Flow<F> = _effect.receiveAsFlow()

    /** Latest state, for subclasses deciding side effects. Never expose it to the UI. */
    protected val currentState: S
        get() = _state.value

    /** Single public entry point for the UI: starts work, sends effects and [dispatch]es results. */
    abstract fun onEvent(event: E)

    /** Pure: (state, result) -> new state. No I/O, no coroutines: the same input always gives the same state. */
    protected abstract fun reduce(state: S, result: R): S

    /** Called once, when [state] is first collected. Override instead of using `init {}`. */
    protected open fun onInitialize() = Unit

    /**
     * Work that only makes sense while someone looks at the screen (the reconnect watcher): starts
     * with the first observer, is cancelled 5 s after the last one leaves and starts again with the
     * next. Suspend for as long as it should run; do not launch from here.
     */
    protected open suspend fun whileObserved() = Unit

    /** Applies [result] through [reduce] atomically. */
    protected fun dispatch(result: R) = _state.update { reduce(it, result) }

    /** Queues a one-off [effect] (e.g. navigation) for the UI, synchronously and in order. */
    protected fun sendEffect(effect: F) {
        _effect.trySend(effect)
    }
}
