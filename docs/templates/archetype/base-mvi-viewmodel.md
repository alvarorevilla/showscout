# Archetype — BaseMviViewModel

`:core:architecture:presentation` · pkg `core.architecture.presentation`

## Purpose
The shared MVI skeleton for every screen: one immutable `state` stream, one `onEvent` entry point, a pure reducer,
and a separate stream of one-off effects (navigation). Subclasses only describe user events, the results that change
state, how they change it and which effects they send.

## Why it is designed this way
- **Unidirectional flow.** The UI sends events and renders state; it never mutates state. This follows the official
  Android UI layer guidance and makes every state change traceable to an event.
- **Reducer as a method `reduce(state, result)`.** Keeping it pure (no I/O, no coroutines) means all state logic can
  be followed result by result with no timing involved, and `dispatch` applies it with `_state.update`, which is atomic even if
  two results arrive concurrently.
- **User events and results are two types** (decision "Internal results"). `onEvent(E)` is the UI's door and takes
  only what the user did; `dispatch(R)` and `reduce(state, R)` are `protected` and take only results (loaded,
  failed, loading, and what a user event changes on screen). The type, not a convention, keeps the screen from
  injecting a result, and a ViewModel can keep `R` `internal`, so no public signature carries domain types. One
  reducer still owns every state change. *Rejected:* one event type `E` for both, with internal results by
  convention; a wrapper `Mutation` type over both (the reducer would still accept user events it ignores).
- **Lazy, idempotent `onInitialize()` instead of `init {}`.** Work in `init` starts at construction, before anything
  observes the state, and runs during tests before they can set up fakes. Here it starts when `state` is first
  collected, and the `initialized` flag guarantees it runs once even when the UI re-subscribes (configuration
  change, returning from the back stack). This mirrors the "load on first collection" pattern recommended in
  official Android guidance.
- **`stateIn(WhileSubscribed(5_000))`.** It survives the brief gap of a configuration change without restarting.
  Exactly what stops 5 s after the UI disappears: what is collected in the `state` upstream, that is the copy of
  `_state` and `whileObserved`. What does not stop: work launched in `viewModelScope` from `onInitialize()` or
  `onEvent` (the search pipeline, a detail load), which ends on its own, when a newer load cancels it, or when the
  ViewModel is cleared; its result waits in `_state` for the next observer.
- **`whileObserved` for work that only makes sense on screen** (the reconnect watcher). It is merged into the
  `state` upstream as a flow that never emits, so it starts with the first observer, is cancelled with the upstream
  and starts again with the next observer; a reconnection while nobody watches sends no request. *Rejected:*
  watching `subscriptionCount` in each ViewModel (copies of the same logic); moving the loads into the upstream (a
  load would be cancelled and repeated after every short trip to the background).
- **`whileObserved(isReturning)`: the base counts the observations.** `isReturning` is `false` the first time and
  `true` on every return, when a reconnection may have been missed while nobody watched; each ViewModel only says
  which of its errors waits for the network. *Rejected:* an `observedBefore` flag copied in every ViewModel.
- **`Channel` for effects, not `StateFlow`/`SharedFlow`.** An effect must be handled exactly once. A `StateFlow`
  would replay the last navigation on re-subscription; a `SharedFlow` without replay drops effects sent while no
  collector is active. An unlimited `Channel` keeps them until the UI collects and delivers each, in order, to its single collector (the route); `trySend` queues synchronously, without a coroutine per effect.
- **Four type parameters `S, E, R, F`.** State, event, result and effect are distinct types per screen (one file
  each), so the compiler rejects sending an event of another screen, or a result from the UI.
- **`currentState` is protected.** Subclasses can read the latest state to decide side effects; the UI only sees
  the `StateFlow`.
- **`reducedState` for observed work.** Work in `whileObserved` that reacts to the state (the automatic retry
  watches the visible error) collects `reducedState`, the reducer's own `StateFlow`. *Rejected:* collecting `state`
  there, which would count as an observer and keep the screen started for good.
- **One `LatestAttemptRunner` for every retryable load** (same module). Each new attempt (a new search, a Retry, a
  reconnection) cancels the running one in the call, and an answer whose attempt is no longer the requested one is
  dropped on delivery, so a Retry tapped while an older answer is being delivered always wins, in both screens.
  *Rejected:* `flatMapLatest` over a flow of attempts alone (it cancels only at its collector's next dispatch, and a
  buffered answer still lands); a copy of the two protections in each screen.

## Rules
- No work in `init {}`; start loading in `onInitialize()`.
- `reduce` is pure: no coroutines, no repository calls, no effects. Side effects go in `onEvent`; results of the
  work it starts come back with `dispatch` and the results type (e.g. `Loading`, `Loaded`, `Failed`); `onEvent`, the
  UI's entry point, cannot take them.
- Work that must not run unobserved goes in `whileObserved(isReturning)` (suspend for as long as it runs; do not
  launch); pass `isReturning` on by name (`isReturning = isReturning`).
- A ViewModel without one-off effects passes `Nothing` as `F` (`SettingsViewModel`): no empty `XEffect` type, and
  `sendEffect` cannot be called.
- Navigation and other one-shot actions go through `sendEffect`, never through state.
- Collect `state` with `collectAsStateWithLifecycle` and `effect` with `ObserveEffects` (`repeatOnLifecycle(STARTED)` on `Dispatchers.Main.immediate`, `:core:ui`, so an effect taken from the channel is never lost on STOP) in the route; a plain `LaunchedEffect` can collect while the app is in the background. Pass the ViewModel's `effect` itself (one non-replaying flow). The handler is `(F) -> Unit`: effects are handled one after another, so a suspending one (a snackbar) would hold back the next; the route shows the snackbar in its own `rememberCoroutineScope`.
- In tests, create the ViewModel in `@Before`, after `MainDispatcherRule` has replaced `Dispatchers.Main`; created in a property initializer, `viewModelScope` is built before the test dispatcher is in place and the test runs on the wrong (or a real background) dispatcher, so it becomes flaky.

## Template
```kotlin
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
```
Implementations: [viewmodel](../classes/viewmodel.md).

The runner every retryable load goes through (`:core:architecture:presentation`; the search planner and the detail):
```kotlin
/**
 * Runs only the latest requested attempt of a load: each [replace] (a new search, a Retry, a
 * reconnection) is a new attempt that supersedes the one before, even with the same request. The
 * search planner and the detail screen share it, so both screens cancel the same way.
 *
 * Strict about superseded attempts, on any dispatcher:
 * - [replace] cancels the running attempt itself, in the call: `flatMapLatest` alone cancels it
 *   only at its collector's next dispatch, and on a queued main thread a request answering at that
 *   instant completed first;
 * - each answer travels with its attempt and is dropped on delivery unless that attempt is still
 *   the requested one, so an answer already buffered in `flatMapLatest` when the user tapped Retry
 *   never reaches the screen. Dropping by request could not tell two attempts of one request apart.
 *
 * Plain state, no lock: `running` is only touched on the main thread. Lint flags a call of
 * [replace] or the building of [results] off the main thread; `@MainThread` cannot check where the
 * flow is collected, so the collector must stay on Main (`viewModelScope`), which a downstream
 * `flowOn` would break. *Rejected:* a flow of attempt numbers with `flatMapLatest` only (an answer
 * delivered a few main-thread tasks after the tap still landed after the Retry); a copy of these
 * two protections in each screen; a lock or an atomic for `running` (it would hide a call off the
 * main thread instead of flagging it).
 *
 * @param first the request the first attempt runs, as soon as [results] is collected.
 */
public class LatestAttemptRunner<T>(first: T) {

    private val attempts = MutableStateFlow(Attempt(first, number = 0))

    /** The coroutine of the running attempt, cancelled by the next [replace]. */
    private var running: Job? = null

    /** The request of the latest attempt. */
    public val requested: T get() = attempts.value.request

    /** A new attempt running [request]; the running one is cancelled now. */
    @MainThread
    public fun replace(request: T) {
        running?.cancel()
        attempts.update { last -> Attempt(request, last.number + 1) }
    }

    /**
     * The answers of the requested attempts, each from [run] for its request. One collector only
     * (the ViewModel's): the runner records the running attempt here, so a second collector would
     * run every attempt twice. Collect it on the main thread: `@MainThread` checks only where it
     * is built.
     */
    @MainThread
    @OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
    public fun <R> results(run: (request: T) -> Flow<R>): Flow<R> = attempts
        .flatMapLatest { attempt ->
            flow {
                running = currentCoroutineContext().job
                emitAll(run(attempt.request).map { result -> Answer(attempt, result) })
            }
        }
        .filter { answer -> answer.attempt == attempts.value }
        .map { answer -> answer.result }

    /**
     * One attempt: its [request] and its [number], so two are equal only if they are the same
     * attempt (a `StateFlow` drops repeats, and a Retry of the same request must still replace it).
     */
    private data class Attempt<T>(val request: T, val number: Int)

    /** One [result] of [attempt], delivered only while [attempt] is the requested one. */
    private class Answer<T, R>(val attempt: Attempt<T>, val result: R)
}
```

## How to test it
Use `MainDispatcherRule(StandardTestDispatcher())`, collect `state` in `backgroundScope` (this triggers
`onInitialize`), send events, advance virtual time and assert on `state.value`. `LatestAttemptRunnerTest` collects the
runner itself on a queued dispatcher and replaces an attempt at every interleaving after its answer is released (the
collector is the observer, so nothing lags behind what a ViewModel would dispatch). See [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- Loading twice after rotation, or loading before tests have configured their fakes.
- Navigation firing again when the screen is re-subscribed.
- A request (an automatic retry) made for a screen nobody is looking at.
- State mutated from many places instead of through one reducer.
- Screens with inconsistent public APIs (`load()`, `search()`, `onClick()` instead of `onEvent`).
