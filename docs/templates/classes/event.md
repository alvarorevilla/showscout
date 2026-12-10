# Class — event

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · `sealed interface`

## Purpose
`SearchEvent` is the closed set of things that can happen to the search screen: user intents and internal results of
the search pipeline. It is the input type of `onEvent(event)` and of the pure `reduce(state, event)`.

## Why it is designed this way
- **One sealed type for user intents and internal results.** Both kinds go through the same reducer, so every
  state change is traceable to one event and testable as `reduce(state, event)`. Internal results (`Loading`,
  `Loaded`, `TopRatedLoaded`, `Failed`) are emitted by the search flow and applied with `dispatch`; each carries
  its query, so the reducer drops a result that is no longer the field's.
  *Rejected:* mutating state directly from the coroutine that receives the result — it splits state logic across
  callbacks and makes the reducer incomplete.
- **Sealed, so `when` is exhaustive without `else`.** Adding an event forces both `onEvent` and `reduce` to handle it
  at compile time ([code-style](../../conventions/code-style.md)).
- **Events carry data, not behavior:** `ShowClicked(showId, name)`; the field's text is not an event from the UI (the field edits a `TextFieldState`), the ViewModel turns it into the internal `QueryChanged`. The ViewModel decides what they
  mean (update the query flow, send an effect).
- **`Retry` is an object, not a re-sent query.** It starts a new immediate load of the field's text, with an `attempt`
  counter so a repeat is a new value ([cancellation](../../architecture/cancellation.md)).
- **`Failed` carries `DataError`, not a message:** the reducer maps it to an `ErrorUi`, keeping the event
  independent of resources.
- **`Submitted` is separate from `QueryChanged`.** The keyboard's Search action means "I finished typing": it skips the
  debounce and searches at once.
- **A blank query is not "cleared": it loads the top-rated shows** (`TopRatedLoaded`); one character shows
  `TooShort` at once, decided by the reducer when the text changes (no event, nothing searched).
- **Separate from State and Effect, one type per file:** each answers a different question (what happened / what is
  shown / what to do once).

## Rules
- `sealed interface XEvent`; `data object` for events without payload, `data class` otherwise.
- Group user events first, internal results after, with a comment separating them.
- Payloads are ids, strings and domain results; no lambdas, `Context` or Compose types.
- The UI only sends user events; internal events are dispatched by the ViewModel.

## Template
```kotlin
/**
 * Everything that can happen on the search screen. User events come from the UI; internal ones come
 * from the ViewModel (the field's text, the search pipeline), never from the UI. Every case is
 * handled by an exhaustive `when`.
 */
sealed interface SearchEvent {
    // User

    /** Keyboard Search action: search the current query now, skipping the debounce. */
    data object Submitted : SearchEvent

    /** Re-runs the current query even if it has not changed. */
    data object Retry : SearchEvent

    /** Translated into a navigation effect; state does not change. */
    data class ShowClicked(val showId: Int, val name: String) : SearchEvent

    /** No app could open a link (the TVMaze credit); reported instead of crashing. */
    data object LinkFailed : SearchEvent

    // Internal. Each pipeline result belongs to a query (its own, or the blank field for the
    // top-rated list): the reducer drops a result whose query is no longer the field's.

    /** The field's text changed: the ViewModel reads it from its `TextFieldState`. */
    data class QueryChanged(val query: String) : SearchEvent

    /** The blank query's list: the top-rated shows. Applied only while the field is blank. */
    data class TopRatedLoaded(val shows: List<Show>) : SearchEvent

    /** [query]'s answer takes longer than the loading delay: show the skeleton. */
    data class Loading(val query: String) : SearchEvent

    data class Loaded(val query: String, val shows: List<Show>) : SearchEvent

    data class Failed(val query: String, val error: DataError) : SearchEvent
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
