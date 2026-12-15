# Class — event and result

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · `sealed interface` × 2

## Purpose
`SearchEvent` is the closed set of things the user can do on the search screen: the input type of `onEvent(event)`,
the only thing the UI can send. `SearchResult` is the closed set of things that change the search state: produced
by the ViewModel (the field's text, the search pipeline), applied with `dispatch` and read only by the pure
`reduce(state, result)`.

## Why it is designed this way
- **Two types: user events and internal results** (decision "Internal results"). The type, not a convention, keeps
  the screen from injecting a result: `onEvent` takes a `SearchEvent` and `dispatch` is `protected`. `SearchResult`
  is `internal` (and so is the ViewModel), so no public signature carries the domain `Show` or `DataError`.
  *Rejected:* one public event type with internal results by convention — anything holding `onEvent` could send a
  fake `Loaded`, and the public type exposed domain types.
- **One reducer, over results.** Every state change is one `SearchResult`, testable through `reduce`; a user event
  that changes the state does so through a result (the field's text becomes `QueryChanged`). Pipeline results
  (`Loading`, `Loaded`, `HighlyRatedLoaded`, `Failed`) are emitted by the search flow; each carries its query, so the
  reducer drops a result that is no longer the state's.
  *Rejected:* mutating state directly from the coroutine that receives the result — it splits state logic across
  callbacks and makes the reducer incomplete.
- **Sealed, so `when` is exhaustive without `else`.** Adding an event forces `onEvent` to handle it, adding a result
  forces `reduce` to, at compile time ([code-style](../../conventions/code-style.md)).
- **Events carry data, not behavior:** `ShowClicked(showId, name)`; the field's text is not an event from the UI (the
  field edits a `TextFieldState`), the ViewModel turns it into the result `QueryChanged`. The ViewModel decides what
  events mean (replace the load, send an effect).
- **Events are past-tense facts** (`ShowClicked`, `RetryClicked`, `BackClicked`, `LinkFailed`): what the user did, not
  what the ViewModel should do. The automatic retry is not an event: the ViewModel calls its own `retry()`.
- **`RetryClicked` is an object, not a re-sent query.** The ViewModel follows the field, then the planner starts a new
  immediate load of its text, with the next `attempt`, so a repeat is a new value
  ([cancellation](../../architecture/cancellation.md)).
- **`Failed` carries `DataError`, not a message:** the state keeps it and the screen draws its `errorUi`, keeping the
  result independent of resources.
- **`Submitted` is separate from `QueryChanged`.** The keyboard's Search action means "I finished typing": it skips the
  debounce and searches at once.
- **A blank query is not "cleared": it loads the highly rated shows** (`HighlyRatedLoaded`); one character shows
  `TooShort` at once, decided by the reducer when the text changes (nothing searched).
- **Separate from State and Effect, one type per file:** each answers a different question (what the user did / what
  changed / what is shown / what to do once).

## Rules
- `internal sealed interface XEvent` and `internal sealed interface XResult`, each in its own file; `data object`
  for cases without payload, `data class` otherwise.
- Events: user actions only; payloads are ids and strings, no domain types, lambdas, `Context` or Compose types.
- Results: payloads are ids, strings and domain results; only the ViewModel creates and dispatches them.
- A ViewModel whose results are `internal` is `internal` too (with its route); settings reaches `MainActivity`
  through the public `ThemeSettings`, so its ViewModel, events and results stay `internal`.

## Template
```kotlin
/**
 * What the user does on the search screen: the only input the UI can send. Typing is not an event
 * (the field edits the ViewModel's `TextFieldState`), and the pipeline's results are
 * [SearchResult], which only the ViewModel dispatches. Every case is handled by an exhaustive
 * `when`.
 */
internal sealed interface SearchEvent {
    /** Keyboard Search action: search the current query now, skipping the debounce. */
    data object Submitted : SearchEvent

    /** Re-runs the current query even if it has not changed. */
    data object RetryClicked : SearchEvent

    /** Translated into a navigation effect; state does not change. */
    data class ShowClicked(val showId: Int, val name: String) : SearchEvent

    /** No app could open a link (the TVMaze credit); reported instead of crashing. */
    data object LinkFailed : SearchEvent
}
```

```kotlin
/**
 * What changes the search state, dispatched only by `SearchViewModel` (the field's text, the search
 * pipeline) and read only by its reducer. Internal and apart from [SearchEvent], so the screen
 * cannot send one and no public signature carries the domain [Show] or [DataError]. Each pipeline
 * result belongs to a query (its own, or the blank field for the highly rated list): the reducer
 * drops a result whose query is no longer the state's.
 */
internal sealed interface SearchResult {
    /**
     * The field holds a new search, [query] (normalized): its content replaces the previous one at
     * once. Dispatched only for a new search, so the same search with other spaces changes nothing.
     */
    data class QueryChanged(val query: String) : SearchResult

    /** The blank query's list: the highly rated shows. Applied only while the field is blank. */
    data class HighlyRatedLoaded(val shows: List<Show>) : SearchResult

    /** [query]'s answer takes longer than the loading delay: show the skeleton. */
    data class Loading(val query: String) : SearchResult

    /** [query]'s answer: Empty when [shows] is empty, Success otherwise. */
    data class Loaded(val query: String, val shows: List<Show>) : SearchResult

    data class Failed(val query: String, val error: DataError) : SearchResult

    /**
     * The network monitor's value while observed: the error's note follows it. The one result
     * that belongs to no query, so the reducer always applies it.
     */
    data class ConnectivityChanged(val isOnline: Boolean) : SearchResult
}
```

## How to test it
Call `onEvent` on the ViewModel and assert the resulting state or effect with Turbine; results are driven through
the fake repository and verified through the states they produce. See [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- State changed from several places outside the reducer.
- New events silently ignored because of a catch-all `else`.
- Retry not working for an unchanged query.
- Error text resolved in the wrong layer.
- A screen (or a test) faking a pipeline result through `onEvent`.
