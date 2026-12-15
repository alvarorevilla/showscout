# Class — state

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · immutable `data class`

## Purpose
`SearchState` is everything the search screen needs to render, at one point in time. The screen is a pure function
of it; it is produced only by the ViewModel's reducer and exposed as `StateFlow<SearchState>`.

## Why it is designed this way
- **Immutable `data class` with defaults.** The reducer returns `state.copy(...)`; there is no mutation, so every
  emission is a consistent snapshot and `StateFlow` can skip equal values. The ViewModel builds the first state
  from the (possibly restored) query with `initialState(query)`; the defaults (`SearchState()`: blank query, Loading)
  are what first launch looks like, and serve tests and previews.
- **Mutually exclusive content as a sealed type.** `SearchContent` is exactly one of TopRated / TooShort / Loading /
  Empty / Success / Error. *Rejected:* flags such as `isLoading`, `error`, `shows` side by side — they allow impossible
  combinations (loading and error at once) and every composable would need to reconcile them. An exhaustive `when`
  over `SearchContent` forces each UX state to be handled ([ux](../../conventions/ux.md)).
- **The field's text is not in the state.** The field's `TextFieldState` owns it, so typing never waits for a state.
  `query` is the normalized query `content` belongs to, set only by the reducer: results of any other query are
  dropped, so the screen draws `content` as is. *Rejected:* `query` as a copy of the field's text, which the screen
  had to compare with the field in composition.
- **UI models, resource ids and, in `Error`, the `DataError`; never entities.** `Success` carries `ShowUiModel`
  ([ui-model](ui-model.md)); `Error` carries the `DataError` (`cause`, an archetype error value, not a domain entity:
  `LayerRulesTest` keeps `domain.model` types out of UI models) and draws its `errorUi` from `DataError.toErrorUi()`
  (message `@StringRes` + recovery): the ViewModel decides the automatic retry from the domain error
  (`isConnectivity`), and the screen does not map errors or format data, and text stays localizable ([error-ui](../archetype/error-ui.md)).
- **`query` is restored after process death.** The ViewModel builds the initial state from `SavedStateHandle`, so
  the text the user typed survives Android killing the app in the background.
- **One public type per file** (`SearchState.kt`, `SearchContent.kt`): files stay small, diffs are focused and the
  structure is identical in every feature ([code-style](../../conventions/code-style.md)).
- **No `@Immutable`:** strong skipping handles stability unless the compiler reports otherwise.

## Rules
- `data class XState` with a default for every property; only `val`s.
- Model alternatives as a `sealed interface XContent` with `data object` / `data class` cases.
- Hold UI models, primitives, `@StringRes` ids and, in `Error`, the `DataError` behind it; no `Show`, `Context` or
  lambdas.
- One type per file; never mutate state outside `reduce`.

## Template
```kotlin
/** The blank field: the start screen, which shows the top-rated list. */
internal const val EMPTY_QUERY = ""

/**
 * Render model of the search screen, produced only by `SearchViewModel.reduce`. The field's text is
 * not in it: the field's `TextFieldState` owns the text, so typing never waits for a state.
 *
 * @property query the normalized query [content] belongs to (blank for the top-rated list); the
 *   reducer drops every result of another query, so the screen draws [content] as is.
 */
internal data class SearchState(
    val query: String = EMPTY_QUERY,
    val content: SearchContent = SearchContent.Loading
)

/**
 * The single visible body of the search screen. Exactly one case at a time, so contradictory
 * states (loading and error at once) cannot be represented.
 */
internal sealed interface SearchContent {
    /**
     * Blank query: the top-rated shows, so the app shows what it does from the start. Empty only if
     * no show has a rating: then the hint and the TVMaze credit.
     */
    data class TopRated(val shows: List<ShowUiModel>) : SearchContent

    /** One character: tells the user why nothing is searched yet. */
    data object TooShort : SearchContent

    /**
     * The skeleton: from the moment the text changes, or from the start with a restored query,
     * until the answer (strict: the previous content never stays under a new text). On a Retry the
     * error stays for 150 ms first, so a fast answer never flashes it.
     */
    data object Loading : SearchContent

    /** The search for [query] (the trimmed text in the field) succeeded with no results. */
    data class Empty(val query: String) : SearchContent

    data class Success(val shows: List<ShowUiModel>) : SearchContent

    /**
     * The search failed with [cause]. The state keeps the domain error, so the ViewModel decides
     * the automatic retry from it ([DataError.isConnectivity]); [errorUi] is only what the screen
     * draws. *Rejected:* keeping only the [ErrorUi], which made the render model the source of the
     * retry rule.
     */
    data class Error(val cause: DataError) : SearchContent {
        /** Message and recovery (Retry, retry when online) to draw. */
        val errorUi: ErrorUi get() = cause.toErrorUi()
    }
}
```

## How to test it
State is asserted through the ViewModel: send events and compare emitted states with Turbine. See
[test-viewmodel](../tests/test-viewmodel.md). Each `SearchContent` case also gets its own Compose preview.

## Common mistakes it prevents
- Impossible flag combinations and screens that render half-loading, half-error.
- Domain objects or exceptions reaching composables.
- Hardcoded or non-localized error text.
- Large files mixing State, Event and Effect.
