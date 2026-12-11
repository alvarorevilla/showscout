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

## Rules
- No work in `init {}`; start loading in `onInitialize()`.
- `reduce` is pure: no coroutines, no repository calls, no effects. Side effects go in `onEvent`; results of the
  work it starts come back with `dispatch` and the results type (e.g. `Loading`, `Loaded`, `Failed`); `onEvent`, the
  UI's entry point, cannot take them.
- Work that must not run unobserved goes in `whileObserved(isReturning)` (suspend for as long as it runs; do not
  launch); pass `isReturning` on by name (`returning = isReturning`).
- Navigation and other one-shot actions go through `sendEffect`, never through state.
- Collect `state` with `collectAsStateWithLifecycle` and `effect` with `ObserveEffects` (`repeatOnLifecycle(STARTED)` on `Dispatchers.Main.immediate`, `:core:ui`, so an effect taken from the channel is never lost on STOP) in the route; a plain `LaunchedEffect` can collect while the app is in the background. Pass the ViewModel's `effect` itself (one non-replaying flow). The handler is `(F) -> Unit`: effects are handled one after another, so a suspending one (a snackbar) would hold back the next; the route shows the snackbar in its own `rememberCoroutineScope`.
- In tests, create the ViewModel in `@Before`, after `MainDispatcherRule` has replaced `Dispatchers.Main`; created in a property initializer, `viewModelScope` is built before the test dispatcher is in place and the test runs on the wrong (or a real background) dispatcher, so it becomes flaky.

## Template
```kotlin
/**
 * Base for MVI ViewModels: exposes [state] and [effect], applies results through a pure reducer,
 * and starts screen work lazily on first observation. 5 s after the last observer leaves,
 * `WhileSubscribed` stops the upstream ([whileObserved]) but keeps the state. The UI sends only user
 * events ([E]); results ([R]) are dispatched by the ViewModel alone, so the screen cannot inject one.
 *
 * @param S immutable screen state. @param E user events. @param R results, read only by [reduce].
 * @param F one-off effects.
 */
abstract class BaseMviViewModel<S, E, R, F>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    private var initialized = false

    /** Whether [whileObserved] ran before: the next run is a return to the screen. */
    private var observedBefore = false

    /**
     * Starts the screen once when first observed (lazy, idempotent). Survives short re-subscriptions.
     * [whileObserved] is merged in, so it shares the upstream's lifetime; it never emits.
     */
    val state: StateFlow<S> = merge(
        _state.onStart { if (!initialized) { initialized = true; onInitialize() } },
        flow<Nothing> {
            val isReturning = observedBefore
            observedBefore = true
            whileObserved(isReturning)
        }
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialState)

    /** Unlimited so sending never suspends or drops; effects are few and the route drains them. */
    private val _effect = Channel<F>(Channel.UNLIMITED)

    /** One-off effects, each delivered once, in order. Exactly one collector expected: the route. */
    val effect: Flow<F> = _effect.receiveAsFlow()

    /** Latest state, for subclasses deciding side effects. Never expose it to the UI. */
    protected val currentState: S get() = _state.value

    /** Single public entry point for the UI: starts work, sends effects and [dispatch]es results. */
    abstract fun onEvent(event: E)

    /** Pure: (state, result) -> new state. No I/O, no coroutines: the same input always gives the same state. */
    protected abstract fun reduce(state: S, result: R): S

    /** Called once, when [state] is first collected. Override instead of using `init {}`. */
    protected open fun onInitialize() = Unit

    /**
     * Work only while observed: starts with the first observer, cancelled 5 s after the last one leaves.
     * [isReturning] is `false` on the first observation and `true` on every later one.
     */
    protected open suspend fun whileObserved(isReturning: Boolean) = Unit

    /** Applies [result] through [reduce] atomically. */
    protected fun dispatch(result: R) = _state.update { reduce(it, result) }

    /** Queues a one-off [effect] (e.g. navigation) for the UI. */
    protected fun sendEffect(effect: F) {
        _effect.trySend(effect)
    }
}

/** Keeps the upstream alive this long after the UI stops observing (survives a rotation). */
private const val STOP_TIMEOUT_MS = 5_000L
```
Implementations: [viewmodel](../classes/viewmodel.md).

## How to test it
Use `MainDispatcherRule(StandardTestDispatcher())`, collect `state` in `backgroundScope` (this triggers
`onInitialize`), send events, advance virtual time and assert on `state.value`. See [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- Loading twice after rotation, or loading before tests have configured their fakes.
- Navigation firing again when the screen is re-subscribed.
- A request (an automatic retry) made for a screen nobody is looking at.
- State mutated from many places instead of through one reducer.
- Screens with inconsistent public APIs (`load()`, `search()`, `onClick()` instead of `onEvent`).
