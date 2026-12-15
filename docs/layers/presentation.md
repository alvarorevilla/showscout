# Layer — presentation (`:feature:shows:presentation`, `:feature:settings:presentation`)

## Responsibilities
- Turn user events into UI state with MVI on top of `BaseMviViewModel`.
- Run the cancellable search pipeline and call use cases.
- Map domain to `ShowUiModel`, render Compose screens, expose navigation entries.
- No domain logic in composables.

Why: a pure reducer and stateless screens make every visual state reproducible from a `State` value — previewable, unit-testable and free of hidden logic.

## Allowed dependencies
| May depend on | Must not depend on |
|---|---|
| The feature's `domain` | The feature's `data` (DTOs, repository impl) |
| `:core:architecture:{domain, presentation}`, `:core:ui`, `:core:designsystem`, `:core:common` (`NetworkMonitor`) | `:core:network`, Retrofit |
| Compose, Hilt, lifecycle, Navigation 3 | Material 3 and Coil directly (only through `Scout*` components) |
| | Any other feature |

## Packages
| Package | Contents |
|---|---|
| `search` | `SearchState`, `SearchContent`, `SearchEvent`, `SearchResult`, `SearchEffect`, `SearchViewModel`, `SearchRoute` / `SearchScreen`, `ShowRow`, `ShowUiModel` + `Show.toUiModel()` |
| `detail` | `DetailState`, `DetailContent`, `DetailEvent`, `DetailResult`, `DetailEffect`, `DetailViewModel` (assisted injection), `DetailRoute` / `DetailScreen`, `ShowDetailUiModel` (with its `Years`) + `Show.toDetailUiModel()`, `DetailFormatting` (`yearsText`, dates, schedule) |
| `common` | `SkeletonLine` / `lineHeightDp`: a skeleton bar in a box as tall as one line of a text style (row and detail skeletons); `ShowTexts`: separators (drawn as "·", read by TalkBack without it: `readAsParts`), genres and status as TVMaze gives them (three spellings in sentence case) |
| `navigation` | `SearchKey`, `DetailKey`, `showsEntries(...)` |

The settings feature has one package: `SettingsState`, `SettingsEvent`, `SettingsResult`, `SettingsEffect`, `SettingsViewModel` and
`SettingsActions` (the theme switch, placed in the search top bar by `:app`).

## MVI contract
| Piece | Role |
|---|---|
| `XState` | Immutable `data class`; `SearchContent` = `TopRated(shows)` / `TooShort` / `Loading` / `Empty(query)` / `Success(shows)` / `Error(cause: DataError)`, which draws its `errorUi` |
| `XEvent` | Public sealed type of user events only, what the screen sends (search: `Submitted`, `Retry`, `ShowClicked`, `LinkFailed`; detail: `Retry`, `BackClicked`, `LinkFailed`) |
| `XResult` | `internal` sealed type of what changes the state, dispatched only by the ViewModel (search: `QueryChanged`, read from the field's `TextFieldState`; `TopRatedLoaded`, `Loading`, `Loaded`, `Failed`, each belonging to a query, the blank field for the top-rated list; detail: `Loading`, `Loaded`, `Failed`). The UI cannot send one, and no public signature carries domain types (decision "Internal results") |
| `XEffect` | One-off actions through a `Channel`: navigation (`NavigateToDetail(showId, name)`, `NavigateBack`) and snackbar messages (`ShowMessage(messageRes)`) |
| `onEvent` | Only UI entry point; routes user events to work, effects and results |
| `reduce` | Pure `(state, result) -> state`, exhaustive `when` |

## Rules
- One type per file: `XState.kt`, `XEvent.kt`, `XResult.kt`, `XEffect.kt`.
- The shows ViewModels, their results, states, contents, effects, UI models and routes are `internal`: the module's
  public entry point is `showsEntries`; the test tags are public for the E2E tests. Settings' ViewModel is public (read by `MainActivity`), so `SettingsResult` is too.
- The UI calls `onEvent(event)` (a text field edits the ViewModel's `TextFieldState` instead: the official text-field guidance); state changes only through `reduce(state, result)`; one-off actions are `Effect`s (navigation, snackbar messages).
- `reduce` MUST be pure: no coroutines, no I/O, no `Context`.
- Initial loading MUST start in `onInitialize()`, never in `init {}`.
- Stateful route (`XRoute`) owns the ViewModel and collects effects with `ObserveEffects` (non-suspending handler: a snackbar runs in the route's own `rememberCoroutineScope`); stateless `XScreen(state, onEvent, modifier, …)` is `internal` and previewed once per state.
- MUST use `collectAsStateWithLifecycle` (never `collectAsState`).
- `LazyColumn` items MUST be keyed by id and declare a `contentType`; clickable rows MUST have an `onClickLabel`; images use `ScoutAsyncImage` (Coil wrapper with placeholder/error).
- Features MUST build UI only with `Scout*` components (`:core:designsystem`, `:core:ui`); importing `androidx.compose.material3` from a feature is forbidden and fails the architecture tests.
- Composables MUST receive UI models (`ShowUiModel`, `ShowDetailUiModel`), never `Show` or DTOs; all text from string resources.
- Interactive elements under test MUST expose test tags (`SearchTestTags`, `DetailTestTags`).
- Scrolling content draws edge to edge: the screen pads by `padding.withoutBottom()` and the bottom inset is the list's `contentPadding` (or bottom padding inside a `verticalScroll`); the other states pad by it, outside their own scroll.
- Results come back with `dispatch` (`onEvent` cannot take them); work that must not run unobserved (the reconnect watcher) goes in `whileObserved(isReturning)`.

## Pitfalls
- Formatting numbers, dates or genres in `toUiModel()`: UI models keep raw values (`rating: Double?`, `LocalDate`, genres as TVMaze sends them) and composables format them with `AppLocale` and the phone's 12/24 h setting (decision "Numbers in the UI"). Only text without formatting rules (URLs) is built in the mapper; the detail years are numbers (`ShowDetailUiModel.Years`) written by `yearsText`, since "Since 2022" comes from a string resource.
- Passing the ViewModel down into `XScreen` breaks previews and tests; pass `state` and `onEvent`.
- Storing a resolved `String` error in state: store `@StringRes` so the reducer stays free of `Context`.
- Feeding a text field from a `StateFlow` (`value` + `onValueChange`): the round trip can lose characters or move the cursor; give it a `TextFieldState`.
- Using `LaunchedEffect` to collect effects can lose them across lifecycle changes; use `ObserveEffects`.
- Adding `@Immutable` without a compiler stability report (strong skipping is on).

## Concurrency and cancellation
- Presentation **starts and owns cancellation**: the search pipeline runs in `viewModelScope`; `flatMapLatest` cancels the previous search when a new query arrives, so stale results can never be dispatched.
- A new text cancels the running search at the keystroke; the 350 ms debounce runs inside the new load, so fast typing sends one request. Retry and keyboard Search are immediate loads in the same cancellable pipeline. Results carry their query; the reducer drops stale ones.
- `state` uses `stateIn(WhileSubscribed(5000))`: 5 s after the UI stops observing (long enough to survive a configuration change) the state's upstream stops, and with it `whileObserved(isReturning)` (the reconnect watcher), so no automatic retry is sent for a screen nobody sees. It does not stop work already launched in `viewModelScope` (the search pipeline, a detail load): that ends by itself, when a newer load cancels it, or when the ViewModel is cleared.
- Composables never launch business work; they only call `onEvent` (and the search field edits the ViewModel's `TextFieldState`).
→ [cancellation](../architecture/cancellation.md) · [data flow](../architecture/data-flow.md)

## Errors
Presentation **renders** errors: the reducer stores the `DataError` in state and the screen draws its `errorUi` (`DataError.toErrorUi()`: a `@StringRes` message, plus the recovery) with `ScoutError`: Retry, or Back for `NotFound`. Errors whose `DataError.isConnectivity` is true (`Network`) are also retried automatically when `NetworkMonitor` reports the device back online; the ViewModel decides that from the domain error, never from `ErrorUi`. Edge cases per element: [ux](../conventions/ux.md#errors-and-edge-cases-by-element). → [errors](../architecture/errors.md)

## Enforced by architecture tests
Konsist ([test-architecture](../templates/tests/test-architecture.md)) fails the build when:
- a presentation file imports anything from data;
- a feature imports `androidx.compose.material3` instead of `Scout*` components;
- a ViewModel does not extend `BaseMviViewModel`;
- `State`, `Event`, `Result` and `Effect` types do not live in their own files;
- a `*UiModel`'s properties hold a domain model type.
Other rules on this page are checked in review.

## Tests
- `SearchViewModelTest` with `FakeShowRepository` and `MainDispatcherRule(StandardTestDispatcher())`: debounce, retry, state mapping, navigation effect; `SearchCancellationTest`: cancellation at the keystroke and stale results dropped.
- `DetailViewModelTest`: assisted id is loaded; success and error states.
- `SettingsViewModelTest` with `FakeSettingsRepository`: stored theme, one-frame switch.
- `SearchScreenScreenshotTest`, `DetailScreenScreenshotTest`, `SettingsActionsScreenshotTest` (Roborazzi): every content state in light and dark → [test-screenshot](../templates/tests/test-screenshot.md).

## Related
Templates: [state](../templates/classes/state.md) · [event](../templates/classes/event.md) · [effect](../templates/classes/effect.md) · [viewmodel](../templates/classes/viewmodel.md) · [screen](../templates/classes/screen.md) · [navigation entries](../templates/classes/navigation-entries.md) · [ui model](../templates/classes/ui-model.md) · tests: [test-viewmodel](../templates/tests/test-viewmodel.md) · architecture: [cancellation](../architecture/cancellation.md) · [navigation](../architecture/navigation.md) · conventions: [ux](../conventions/ux.md)
