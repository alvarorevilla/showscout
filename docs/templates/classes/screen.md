# Class — screen

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · `@Composable` functions

## Purpose
Renders a feature screen. `SearchRoute` connects the ViewModel to the UI (state, effects, navigation callback);
`SearchScreen` draws a given `SearchState` and reports user intents through `onEvent`.

## Why it is designed this way
- **Stateful Route + stateless Screen** (state hoisting, as in the Android Compose guidance and Now in Android).
  The Route is the only composable that knows the ViewModel; the Screen receives plain data and a lambda.
  This makes the Screen previewable once per state and testable with Compose UI tests without Hilt.
  *Rejected:* passing the ViewModel down into the screen — previews and UI tests would need a ViewModel and DI.
- **`collectAsStateWithLifecycle`,** not `collectAsState`: collection stops when the UI is not visible, so the
  upstream `WhileSubscribed` flows stop too and no work runs in the background.
- **Effects are collected by `ObserveEffects`** (`:core:ui`, `repeatOnLifecycle(STARTED)`) and translated into
  callbacks like `onShowClick`. The Route does not know about back stacks or keys; the feature's
  [navigation entries](navigation-entries.md) decide what a click means.
- **A single `onEvent: (SearchEvent) -> Unit`** instead of one lambda per action: the signature stays stable as
  events are added, and it mirrors the ViewModel's single entry point.
- **Exhaustive `when (state.content)`** renders exactly one of Idle / Loading / Empty / Error / Success
  ([ux](../../conventions/ux.md)).
- **`LazyColumn` items keyed by id:** Compose keeps item state and animations correct when results change.
- **`SearchScreen` is `internal`;** only the Route is the module's public entry point.

## Rules
- `XRoute(callbacks..., viewModel = hiltViewModel())` public; `internal fun XScreen(state, onEvent, modifier)`.
- The Screen never reads a ViewModel, `Flow` or `Context`-derived logic; it only renders `state`.
- Use `collectAsStateWithLifecycle`; collect effects with `ObserveEffects` and an exhaustive `when`.
- Strings from resources; images with `ScoutAsyncImage` (Coil wrapper with placeholder/error); only `Scout*` components, never `material3` directly; meaningful `contentDescription`.
- One `@Preview` per content state.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
/**
 * Stateful entry point: obtains the ViewModel, collects state with the lifecycle and turns
 * effects into navigation callbacks. Contains no rendering logic.
 */
@Composable
fun SearchRoute(onShowClick: (Int) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effect) { effect ->
        when (effect) { is SearchEffect.NavigateToDetail -> onShowClick(effect.showId) }
    }
    SearchScreen(state = state, onEvent = viewModel::onEvent)
}

/**
 * Stateless rendering of [SearchState]. Previewable and UI-testable without DI; every user
 * action is reported as a [SearchEvent].
 */
@Composable
internal fun SearchScreen(
    state: SearchState,
    onEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    // ScoutSearchField(
    //     value = state.query,
    //     onValueChange = { onEvent(SearchEvent.QueryChanged(it)) },
    //     maxLength = MAX_QUERY_LENGTH,                         // the ViewModel caps it too (source of truth)
    //     keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    //     keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); onEvent(SearchEvent.Submitted) }),
    // )
    // when (state.content) {
    //     Idle → hint R.string.search_idle_hint + TVMaze credit; TooShort → plural R.plurals.search_too_short;
    //     Loading → repeat(n) { ShowRowSkeleton() }; Empty → ScoutEmpty();
    //     is Error → ScoutError(content.error, onRetry = { onEvent(Retry) }); // no onBack: start screen
    //     is Success → LazyColumn { items(shows, key = { it.id }) { ShowRow(it) { onEvent(ShowClicked(it.id)) } } }
    // }
}

/** Detail links: opening a URL can fail when no app handles it; report it instead of crashing. */
@Composable
private fun LinkButton(url: String, label: String, onEvent: (DetailEvent) -> Unit) {
    val uriHandler = LocalUriHandler.current
    ScoutButton(
        text = label,
        onClick = {
            try {
                uriHandler.openUri(url)
            } catch (e: IllegalArgumentException) { // thrown when no activity can open the URL
                onEvent(DetailEvent.LinkFailed)      // → DetailEffect.ShowMessage → snackbar
            }
        },
    )
}
```
`ObserveEffects` lives in `:core:ui` (collects with `repeatOnLifecycle(STARTED)`).

### Test tags
UI and E2E tests find nodes through stable tags, never through translated text that changes with the language.
One `object` per screen, next to it:
```kotlin
/** Stable identifiers for UI/E2E tests; independent of language and copy changes. */
internal object SearchTestTags {
    const val FIELD = "search_field"
    const val RETRY = "search_retry"
    const val LIST = "search_list"
}

internal object DetailTestTags {
    const val TITLE = "detail_title"
}
// usage: Modifier.testTag(SearchTestTags.FIELD)
```

## Errors and edge cases handled here
- Keyboard Search: hides the keyboard and sends `Submitted` (search now, no debounce).
- `ScoutError` shows Retry, or Back when the recovery is `GoBack`; network errors also say the app will retry when
  the connection returns.
- External links: `openUri` failures become a snackbar message, never a crash.
- `DetailRoute` hosts a `SnackbarHostState` and shows `DetailEffect.ShowMessage` once.

## How to test it
`SearchScreen` is exercised with previews and Compose UI tests by passing states directly; the full Route with Hilt
and MockWebServer is covered by the E2E flow search → list → detail ([test-e2e](../tests/test-e2e.md)).

## Common mistakes it prevents
- Screens that cannot be previewed or tested without a ViewModel and DI.
- Flows collected while the app is in the background.
- Navigation logic and back-stack access inside composables.
- List rows losing state or animating wrongly because items were not keyed.
