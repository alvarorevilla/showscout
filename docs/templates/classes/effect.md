# Class — effect

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · `sealed interface`

## Purpose
`SearchEffect` describes one-off actions the ViewModel asks the UI to perform exactly once, such as navigating to the
detail screen or showing a snackbar message. Effects are not part of the state: they are delivered through a `Channel` exposed as `effect: Flow`
by `BaseMviViewModel`.

## Why it is designed this way
- **Navigation is an effect, not state.** Navigation happens once; if it were stored in `SearchState` (for example a
  `navigateTo: Int?` field), it would be replayed on recomposition or rotation and need a manual "consumed" event.
  *Rejected:* state flags plus reset events — error-prone and against the unidirectional flow.
- **The ViewModel never holds the back stack or a `NavController`.** It emits `NavigateToDetail(showId, name)`; the route
  translates it into a callback, and the feature's [navigation entries](navigation-entries.md) push `DetailKey`.
  The ViewModel stays testable on the JVM and unaware of Navigation 3.
- **Unlimited `Channel` + `receiveAsFlow()`** (in the [base](../archetype/base-mvi-viewmodel.md)): each effect is
  received by one collector and is kept in the buffer while the UI is stopped, then delivered when collection
  resumes. *Rejected:* `SharedFlow` without replay — effects emitted while no collector is active are lost.
- **Collected with the lifecycle** by `ObserveEffects` (`repeatOnLifecycle(STARTED)`) in the [screen](screen.md),
  so effects are not handled while the UI is in the background.
- **Carries the id and the known name.** The detail screen loads its own data by id; the name only fills its top
  bar meanwhile; see [navigation](../../architecture/navigation.md).
- **Separate file and type from State and Event**, keeping the MVI roles (state, event, result, effect) distinct.

## Rules
- `sealed interface XEffect`; one case per one-off action (navigation, snackbar, external intent).
- Never put anything the screen must re-render after rotation into an effect; that is state.
- Payloads are ids and primitives, never domain objects.
- Emit only through `sendEffect(...)`; handle every case with an exhaustive `when` in the route.

## Template
```kotlin
// :feature:shows:presentation · SearchEffect.kt
/** One-off actions of the search screen, delivered once; never part of the state. */
internal sealed interface SearchEffect {
    /**
     * The id, which the detail reads the show by (from the detail cache while its entry is valid,
     * else the network), and the known name for its top bar.
     */
    data class NavigateToDetail(val showId: Int, val name: String) : SearchEffect

    /** Transient message (snackbar), shown once. */
    data class DisplayMessage(@StringRes val messageRes: Int) : SearchEffect
}

// :feature:shows:presentation · DetailEffect.kt
/** One-off actions of the detail screen, delivered once; never part of the state. */
internal sealed interface DetailEffect {
    /** Back from the top bar, or the recovery of a `NotFound` error. */
    data object NavigateBack : DetailEffect

    /** Transient message (snackbar), e.g. no app can open an external link. */
    data class DisplayMessage(@StringRes val messageRes: Int) : DetailEffect
}
```

## How to test it
Collect `viewModel.effect` with Turbine, send `SearchEvent.ShowClicked(id, name)` and assert
`NavigateToDetail(id, name)` is emitted once; send `LinkFailed` and assert one `DisplayMessage`. See [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- Navigating twice after a rotation because the destination was kept in state.
- ViewModels holding navigation objects, which leaks UI and breaks JVM tests.
- Effects lost while the screen is in the background.
