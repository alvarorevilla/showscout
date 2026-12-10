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
 * Base for MVI ViewModels: exposes [state] and [effect], applies events through a pure reducer,
 * and starts screen work lazily on first observation.
 *
 * What `WhileSubscribed` stops: only what is collected in the [state] upstream, that is the copy of
 * the state and [whileObserved], 5 s after the last observer leaves. What it does not stop: work
 * started from [onInitialize] or [onEvent] in `viewModelScope`, which runs until it ends, a newer
 * load cancels it, or the ViewModel is cleared.
 *
 * @param S immutable screen state.
 * @param E events (from the UI and internal results).
 * @param F one-off effects (navigation, transient messages).
 */
abstract class BaseMviViewModel<S, E, F>(initialState: S) : ViewModel() {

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

    /** Single public entry point for the UI. Handles side effects and calls [dispatch]. */
    abstract fun onEvent(event: E)

    /** Pure: (state, event) -> new state. No I/O, no coroutines, so it is testable as a plain function. */
    protected abstract fun reduce(state: S, event: E): S

    /** Called once, when [state] is first collected. Override instead of using `init {}`. */
    protected open fun onInitialize() = Unit

    /**
     * Work that only makes sense while someone looks at the screen (the reconnect watcher): starts
     * with the first observer, is cancelled 5 s after the last one leaves and starts again with the
     * next. Suspend for as long as it should run; do not launch from here.
     */
    protected open suspend fun whileObserved() = Unit

    /** Applies [event] through [reduce] atomically. */
    protected fun dispatch(event: E) = _state.update { reduce(it, event) }

    /** Queues a one-off [effect] (e.g. navigation) for the UI, synchronously and in order. */
    protected fun sendEffect(effect: F) {
        _effect.trySend(effect)
    }
}
