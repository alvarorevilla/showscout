# Class — state

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · immutable `data class`

## Purpose
`SearchState` is everything the search screen needs to render, at one point in time. The screen is a pure function
of it; it is produced only by the ViewModel's reducer and exposed as `StateFlow<SearchState>`.

## Why it is designed this way
- **Immutable `data class` with defaults.** The reducer returns `state.copy(...)`; there is no mutation, so every
  emission is a consistent snapshot and `StateFlow` can skip equal values. The defaults define the initial screen
  (`SearchState()`), so no separate "initial" factory is needed.
- **Mutually exclusive content as a sealed type.** `SearchContent` is exactly one of Idle / Loading / Empty /
  Success / Error. *Rejected:* flags such as `isLoading`, `error`, `shows` side by side — they allow impossible
  combinations (loading and error at once) and every composable would need to reconcile them. An exhaustive `when`
  over `SearchContent` forces each UX state to be handled ([ux](../../conventions/ux.md)).
- **`query` lives outside `content`.** The text field must keep showing what the user typed while the content
  switches between loading, results and errors.
- **UI models and resource ids, never domain types or raw errors.** `Success` carries `ShowUiModel`
  ([ui-model](ui-model.md)); `Error` carries a `@StringRes` from `DataError.toMessageRes()`, so the screen does not
  map errors or format data, and text stays localizable.
- **One public type per file** (`SearchState.kt`, `SearchContent.kt`): files stay small, diffs are focused and the
  structure is identical in every feature ([code-style](../../conventions/code-style.md)).
- **No `@Immutable`:** strong skipping handles stability unless the compiler reports otherwise.

## Rules
- `data class XState` with a default for every property; only `val`s.
- Model alternatives as a `sealed interface XContent` with `data object` / `data class` cases.
- Hold UI models, primitives and `@StringRes` ids only; no `Show`, `DataError`, `Context` or lambdas.
- One type per file; never mutate state outside `reduce`.

## Template
```kotlin
// SearchState.kt
/**
 * Render model for the search screen. Produced only by `SearchViewModel.reduce`.
 * [query] is independent of [content] so the text field never flickers during loading.
 */
data class SearchState(
    val query: String = "",
    val content: SearchContent = SearchContent.Idle,
)

// SearchContent.kt
/**
 * The single visible body of the search screen. Exactly one case at a time, which makes
 * contradictory states (loading + error) unrepresentable.
 */
sealed interface SearchContent {
    /** No query or a query too short to search: shows the hint. */
    data object Idle : SearchContent
    data object Loading : SearchContent
    /** The search succeeded with zero results; distinct from [Idle]. */
    data object Empty : SearchContent
    data class Success(val shows: List<ShowUiModel>) : SearchContent
    /** Localized message resolved from `DataError`; the screen adds a Retry action. */
    data class Error(@StringRes val messageRes: Int) : SearchContent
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
