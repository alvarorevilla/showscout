package com.alvarorevilla.showscout.core.architecture.presentation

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

/** Keeps the upstream alive this long after the UI stops observing (survives a rotation). */
private const val STOP_TIMEOUT_MS = 5_000L

/**
 * Base for MVI ViewModels: one [state] changed only by the pure [reduce], one entry point for the
 * UI ([onEvent]) and one-off [effect]s. Screen work starts on first observation ([onInitialize]);
 * work that must stop when nobody looks runs in [whileObserved]. 5 s after the last observer
 * leaves, `WhileSubscribed` stops the upstream (that observed work) but keeps the state; work
 * launched in `viewModelScope` from [onInitialize] or [onEvent] is not stopped.
 *
 * User events ([E]) and results ([R]) are two types, so the screen cannot inject a result and a
 * ViewModel can keep its results `internal`. *Rejected:* one event type for both, with results the
 * UI must not send by convention.
 *
 * @param S immutable screen state.
 * @param E user events: the only input the UI can send.
 * @param R results: what the ViewModel's work and the user's events change; only [reduce] reads
 *   them.
 * @param F one-off effects (navigation, transient messages).
 */
public abstract class BaseMviViewModel<S, E, R, F>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)

    /**
     * The reduced state as a stream, for work in [whileObserved] that reacts to it (the automatic
     * retry watches the visible error). Not [state]: collecting it from [whileObserved] would count
     * as an observer and keep the screen started for good.
     */
    protected val reducedState: StateFlow<S> = _state.asStateFlow()
    private var initialized = false

    /** Whether [whileObserved] ran before: the next run is a return to the screen. */
    private var observedBefore = false

    /**
     * Starts the screen once when first observed (lazy, idempotent). Survives short
     * re-subscriptions. [whileObserved] is merged in, so it shares the upstream's lifetime; it
     * never emits.
     */
    public val state: StateFlow<S> = merge(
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

    /** Unlimited so sending never suspends or drops; effects are few and the route drains them. */
    private val _effect = Channel<F>(Channel.UNLIMITED)

    /**
     * One-off effects, each delivered once, in order; kept while the UI is not collecting.
     * Exactly one collector is expected (the screen's route): with several, each effect would reach
     * only one of them.
     */
    public val effect: Flow<F> = _effect.receiveAsFlow()

    /** Latest state, for subclasses deciding side effects. Never expose it to the UI. */
    protected val currentState: S
        get() = _state.value

    /**
     * Single public entry point for the UI: starts work, sends effects and [dispatch]es results.
     */
    public abstract fun onEvent(event: E)

    /**
     * Pure: (state, result) -> new state. No I/O, no coroutines: the same input always gives the
     * same state.
     */
    protected abstract fun reduce(state: S, result: R): S

    /** Called once, when [state] is first collected. Override instead of using `init {}`. */
    protected open fun onInitialize(): Unit = Unit

    /**
     * Work that only makes sense while someone looks at the screen (the reconnect watcher): starts
     * with the first observer, is cancelled 5 s after the last one leaves and starts again with the
     * next. [isReturning] is `false` on the first observation and `true` on every later one, when
     * something may have happened while nobody watched. Suspend for as long as it should run, and
     * launch only inside a `coroutineScope`, so its work is cancelled with it.
     */
    protected open suspend fun whileObserved(isReturning: Boolean): Unit = Unit

    /**
     * [this] as a `StateFlow` with [state]'s lifetime: started by the first collector, stopped
     * 5 s after the last one leaves, so it survives a rotation without restarting. For a value a
     * subclass derives from [state] for a caller that reads only that value (the theme the app
     * shows). *Rejected:* each subclass with its own copy of the timeout, which could drift from
     * [state]'s.
     */
    protected fun <T> Flow<T>.stateWhileObserved(initialValue: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialValue)

    /** Applies [result] through [reduce] atomically. */
    protected fun dispatch(result: R): Unit = _state.update { reduce(it, result) }

    /** Queues a one-off [effect] (e.g. navigation) for the UI, synchronously and in order. */
    protected fun sendEffect(effect: F) {
        _effect.trySend(effect)
    }
}
