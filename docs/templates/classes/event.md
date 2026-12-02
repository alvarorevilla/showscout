# Class — event

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · `sealed interface`

## Purpose
`SearchEvent` is the closed set of things that can happen to the search screen: user intents and internal results of
the search pipeline. It is the input type of `onEvent(event)` and of the pure `reduce(state, event)`.

## Why it is designed this way
- **One sealed type for user intents and internal results.** Both kinds go through the same reducer, so every
  state change is traceable to one event and testable as `reduce(state, event)`. Internal results (`Loading`,
  `Loaded`, `Failed`, `Cleared`) are emitted by the search flow and applied with `dispatch`.
  *Rejected:* mutating state directly from the coroutine that receives the result — it splits state logic across
  callbacks and makes the reducer incomplete.
- **Sealed, so `when` is exhaustive without `else`.** Adding an event forces both `onEvent` and `reduce` to handle it
  at compile time ([code-style](../../conventions/code-style.md)).
- **Events carry data, not behavior:** `QueryChanged(query)`, `ShowClicked(showId)`. The ViewModel decides what they
  mean (update the query flow, send an effect).
- **`Retry` is an object, not a re-sent query.** It bumps a counter combined with the query, so the same query
  re-runs even though `distinctUntilChanged` would otherwise block it ([cancellation](../../architecture/cancellation.md)).
- **`Failed` carries `DataError`, not a message:** the reducer maps it to an `ErrorUi`, keeping the event
  independent of resources.
- **`Submitted` is separate from `QueryChanged`.** The keyboard's Search action means "I finished typing": it skips the
  debounce and searches at once.
- **`Cleared` carries the query** so the reducer can tell an empty field (Idle) from a too-short one (TooShort).
- **Separate from State and Effect, one type per file:** each answers a different question (what happened / what is
  shown / what to do once).

## Rules
- `sealed interface XEvent`; `data object` for events without payload, `data class` otherwise.
- Group user events first, internal results after, with a comment separating them.
- Payloads are ids, strings and domain results; no lambdas, `Context` or Compose types.
- The UI only sends user events; internal events are dispatched by the ViewModel.

## Template
```kotlin
// SearchEvent.kt
/**
 * Everything that can change the search screen. Every case is handled by `onEvent` and
 * reduced by `reduce`; the compiler enforces it through exhaustive `when`.
 */
sealed interface SearchEvent {
    // user
    data class QueryChanged(val query: String) : SearchEvent
    /** Keyboard Search action: search the current query now, skipping the debounce. */
    data object Submitted : SearchEvent
    /** Re-runs the current query even if it has not changed. */
    data object Retry : SearchEvent
    /** Does not change state; translated into a navigation effect. */
    data class ShowClicked(val showId: Int) : SearchEvent

    // internal results (dispatched by the search pipeline, never by the UI)
    /** Query below the minimum length: Idle if blank, TooShort otherwise. */
    data class Cleared(val query: String) : SearchEvent
    data object Loading : SearchEvent
    data class Loaded(val shows: List<Show>) : SearchEvent
    data class Failed(val error: DataError) : SearchEvent
}

// DetailEvent.kt
sealed interface DetailEvent {
    // user
    data object Retry : DetailEvent
    /** Toolbar back, or the Back action of a `NotFound` error. */
    data object BackClicked : DetailEvent
    /** No app could open an external link; reported by the screen instead of crashing. */
    data object LinkFailed : DetailEvent

    // internal results
    data object Loading : DetailEvent
    data class Loaded(val show: Show) : DetailEvent
    data class Failed(val error: DataError) : DetailEvent
}
```

## How to test it
Call `onEvent` on the ViewModel and assert the resulting state or effect with Turbine; internal events are verified
through the states they produce. See [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- State changed from several places outside the reducer.
- New events silently ignored because of a catch-all `else`.
- Retry not working for an unchanged query.
- Error text resolved in the wrong layer.
