# Class — state

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · immutable `data class`

## Purpose
`SearchState` is everything the search screen needs to render, at one point in time. The screen is a pure function
of it; it is produced only by the ViewModel's reducer and exposed as `StateFlow<SearchState>`.

## Why it is designed this way
- **Immutable `data class` with defaults.** The reducer returns `state.copy(...)`; there is no mutation, so every
  emission is a consistent snapshot and `StateFlow` can skip equal values. The defaults define the initial screen
  (`SearchState()`), so no separate "initial" factory is needed.
- **Mutually exclusive content as a sealed type.** `SearchContent` is exactly one of Idle / TooShort / Loading /
  Empty / Success / Error. *Rejected:* flags such as `isLoading`, `error`, `shows` side by side — they allow impossible
  combinations (loading and error at once) and every composable would need to reconcile them. An exhaustive `when`
  over `SearchContent` forces each UX state to be handled ([ux](../../conventions/ux.md)).
- **`query` lives outside `content`.** The text field must keep showing what the user typed while the content
  switches between loading, results and errors.
- **UI models and resource ids, never domain types or raw errors.** `Success` carries `ShowUiModel`
  ([ui-model](ui-model.md)); `Error` carries an `ErrorUi` from `DataError.toErrorUi()` (message `@StringRes` + recovery), so
  the screen does not map errors or format data, and text stays localizable ([error-ui](../archetype/error-ui.md)).
- **`query` is restored after process death.** The ViewModel builds the initial state from `SavedStateHandle`, so
  the text the user typed survives Android killing the app in the background.
- **One public type per file** (`SearchState.kt`, `SearchContent.kt`): files stay small, diffs are focused and the
  structure is identical in every feature ([code-style](../../conventions/code-style.md)).
- **No `@Immutable`:** strong skipping handles stability unless the compiler reports otherwise.

## Rules
- `data class XState` with a default for every property; only `val`s.
- Model alternatives as a `sealed interface XContent` with `data object` / `data class` cases.
- Hold UI models, primitives, `@StringRes` ids and `ErrorUi` only; no `Show`, `DataError`, `Context` or lambdas.
- One type per file; never mutate state outside `reduce`.

## Template
```kotlin
// SearchState.kt
/**
 * Render model for the search screen. Produced only by `SearchViewModel.reduce`.
 * [query] is independent of [content] so the text field never flickers during loading.
 */
data class SearchState(
    val query: String = EMPTY_QUERY,
    val content: SearchContent = SearchContent.Idle,
)

private const val EMPTY_QUERY = ""

// SearchContent.kt
/**
 * The single visible body of the search screen. Exactly one case at a time, which makes
 * contradictory states (loading + error) unrepresentable.
 */
sealed interface SearchContent {
    /** Empty query: shows "Search for a show". */
    data object Idle : SearchContent
    /** 1 character: shows "Type at least 2 characters", so the user knows why nothing is searched. */
    data object TooShort : SearchContent
    /** Shown only if the request takes longer than 150 ms (no skeleton flash on cache hits). */
    data object Loading : SearchContent
    /** The search succeeded with zero results; distinct from [Idle]. */
    data object Empty : SearchContent
    data class Success(val shows: List<ShowUiModel>) : SearchContent
    /** Message and recovery (Retry / retry when online / Back) resolved from `DataError`. */
    data class Error(val error: ErrorUi) : SearchContent
}

// DetailState.kt / DetailContent.kt — same shape for the detail screen
data class DetailState(val content: DetailContent = DetailContent.Starting)

sealed interface DetailContent {
    /** First 150 ms of a load: nothing drawn, so a cached show never flashes the skeleton. */
    data object Starting : DetailContent
    data object Loading : DetailContent
    data class Success(val show: ShowDetailUiModel) : DetailContent
    /** `NotFound` maps to `Recovery.GoBack`: the screen offers Back instead of Retry. */
    data class Error(val error: ErrorUi) : DetailContent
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
