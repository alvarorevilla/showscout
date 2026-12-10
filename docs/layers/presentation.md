# Layer — presentation (`:feature:shows:presentation`)

## Responsibilities
- Turn user events into UI state with MVI on top of `BaseMviViewModel`.
- Run the cancellable search pipeline and call use cases.
- Map domain to `ShowUiModel`, render Compose screens, expose navigation entries.
- No domain logic in composables.

Why: a pure reducer and stateless screens make every visual state reproducible from a `State` value — previewable, unit-testable and free of hidden logic.

## Allowed dependencies
| May depend on | Must not depend on |
|---|---|
| `:feature:shows:domain` | `:feature:shows:data` (DTOs, repository impl) |
| `:core:architecture:presentation`, `:core:ui`, `:core:designsystem` | `:core:network`, Retrofit |
| Compose, Material 3, Hilt, lifecycle, Navigation 3, Coil | Any other feature |

## Packages
| Package | Contents |
|---|---|
| `search` | `SearchState`, `SearchContent`, `SearchEvent`, `SearchEffect`, `SearchViewModel`, `SearchScreen` |
| `detail` | `DetailState`, `DetailEvent`, `DetailEffect`, `DetailViewModel` (assisted injection), `DetailScreen` |
| `model` | `ShowUiModel` + `Show.toUiModel()` |
| `navigation` | `SearchKey`, `DetailKey`, `showsEntries(...)` |

## MVI contract
| Piece | Role |
|---|---|
| `XState` | Immutable `data class`; `SearchContent` = `TopRated(shows)` / `TooShort` / `Loading` / `Empty(query)` / `Success(shows)` / `Error(ErrorUi)` |
| `XEvent` | Sealed: user events (`Submitted`, `Retry`, `ShowClicked`, `LinkFailed`) + internal ones (`QueryChanged`, read from the field's `TextFieldState`; `TopRatedLoaded`, `Loading`, `Loaded`, `Failed`; each belongs to a query, the blank field for the top-rated list) |
| `XEffect` | One-off actions through a `Channel` (`NavigateToDetail(showId, name)`) |
| `onEvent` | Only UI entry point |
| `reduce` | Pure `(state, event) -> state`, exhaustive `when` |

## Rules
- One type per file: `XState.kt`, `XEvent.kt`, `XEffect.kt`.
- The UI calls `onEvent(event)` (a text field edits the ViewModel's `TextFieldState` instead: Google's text-field guidance); state changes only through `reduce(state, event)`; one-off actions are `Effect`s (navigation).
- `reduce` MUST be pure: no coroutines, no I/O, no `Context`.
- Initial loading MUST start in `onInitialize()`, never in `init {}`.
- Stateful route (`XRoute`) owns the ViewModel and collects effects with `ObserveEffects` (non-suspending handler: a snackbar runs in the route's own `rememberCoroutineScope`); stateless `XScreen(state, onEvent, modifier)` is `internal` and previewed once per state.
- MUST use `collectAsStateWithLifecycle` (never `collectAsState`).
- `LazyColumn` items MUST be keyed by id and declare a `contentType`; clickable rows MUST have an `onClickLabel`; images use `ScoutAsyncImage` (Coil wrapper with placeholder/error).
- Features MUST build UI only with `Scout*` components (`:core:designsystem`, `:core:ui`); importing `androidx.compose.material3` from a feature is forbidden and fails the architecture tests.
- Composables MUST receive `ShowUiModel`, never `Show` or DTOs; all text from string resources.
- Interactive elements under test MUST expose test tags (`SearchTestTags`, `DetailTestTags`).
- Scrolling content draws edge to edge: the screen pads by `padding.withoutBottom()` and the bottom inset is the list's `contentPadding` (or bottom padding inside a `verticalScroll`); content that does not scroll pads by it.
- Internal results come back with `dispatch`, not `onEvent`; work that must not run unobserved (the reconnect watcher) goes in `whileObserved()`.

## Pitfalls
- Formatting (`"2012 · Drama"`, rating text) inside a composable: do it in `toUiModel()`.
- Passing the ViewModel down into `XScreen` breaks previews and tests; pass `state` and `onEvent`.
- Storing a resolved `String` error in state: store `@StringRes` so it follows the locale.
- Feeding a text field from a `StateFlow` (`value` + `onValueChange`): the round trip can lose characters or move the cursor; give it a `TextFieldState`.
- Using `LaunchedEffect` to collect effects can lose them across lifecycle changes; use `ObserveEffects`.
- Adding `@Immutable` without a compiler stability report (strong skipping is on).

## Concurrency and cancellation
- Presentation **starts and owns cancellation**: the search pipeline runs in `viewModelScope`; `flatMapLatest` cancels the previous search when a new query arrives, so stale results can never be dispatched.
- A new text cancels the running search at the keystroke; the 350 ms debounce runs inside the new load, so fast typing sends one request. Retry and keyboard Search are immediate loads in the same cancellable pipeline. Results carry their query; the reducer drops stale ones.
- `state` uses `stateIn(WhileSubscribed(5000))`: 5 s after the UI stops observing (long enough to survive a configuration change) the state's upstream stops, and with it `whileObserved()` (the reconnect watcher), so no automatic retry is sent for a screen nobody sees. It does not stop work already launched in `viewModelScope` (the search pipeline, a detail load): that ends by itself, when a newer load cancels it, or when the ViewModel is cleared.
- Composables never launch business work; they only call `onEvent`.
→ [cancellation](../architecture/cancellation.md) · [data flow](../architecture/data-flow.md)

## Errors
Presentation **renders** errors: the reducer stores `DataError.toErrorUi()` in state (a `@StringRes` message that follows the locale, plus the recovery), and the screen shows `ScoutError` with Retry, or Back for `NotFound`. Network errors are also retried automatically when `NetworkMonitor` reports the device back online. Edge cases per element: [ux](../conventions/ux.md#errors-and-edge-cases-by-element). → [errors](../architecture/errors.md)

## Enforced by architecture tests
Konsist ([test-architecture](../templates/tests/test-architecture.md)) fails the build when:
- a presentation file imports anything from data;
- a feature imports `androidx.compose.material3` instead of `Scout*` components;
- a ViewModel does not extend `BaseMviViewModel`;
- `State`, `Event` and `Effect` types do not live in their own files.
Other rules on this page are checked in review.

## Tests
- `SearchViewModelTest` with `FakeShowRepository` and `MainDispatcherRule(StandardTestDispatcher())`: debounce, stale-result cancellation, retry, state mapping, navigation effect.
- `DetailViewModelTest`: assisted id is loaded; success and error states.
- `SearchScreenScreenshotTest`, `DetailScreenScreenshotTest` (Roborazzi): every content state in light and dark → [test-screenshot](../templates/tests/test-screenshot.md).

## Related
Templates: [state](../templates/classes/state.md) · [event](../templates/classes/event.md) · [effect](../templates/classes/effect.md) · [viewmodel](../templates/classes/viewmodel.md) · [screen](../templates/classes/screen.md) · [navigation entries](../templates/classes/navigation-entries.md) · [ui model](../templates/classes/ui-model.md) · tests: [test-viewmodel](../templates/tests/test-viewmodel.md) · architecture: [cancellation](../architecture/cancellation.md) · [navigation](../architecture/navigation.md) · conventions: [ux](../conventions/ux.md)
