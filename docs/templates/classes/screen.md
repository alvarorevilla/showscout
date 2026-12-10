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
- **`collectAsStateWithLifecycle`,** not `collectAsState`: collection stops when the UI is not visible, and 5 s
  later `WhileSubscribed` stops the state's upstream and the ViewModel's `whileObserved()` work (the reconnect
  watcher). Loads already started in `viewModelScope` are not stopped: they finish, and their result waits in the
  state ([base ViewModel](../archetype/base-mvi-viewmodel.md)).
- **Effects are collected by `ObserveEffects`** (`:core:ui`, `repeatOnLifecycle(STARTED)`) and translated into
  callbacks like `onShowClick`. The Route does not know about back stacks or keys; the feature's
  [navigation entries](navigation-entries.md) decide what a click means. The handler cannot suspend: a snackbar
  is shown in the Route's own `rememberCoroutineScope`, so a navigation sent after a message never waits for it.
- **Edge-to-edge lists:** the Screen pads by `padding.withoutBottom()` and gives the bottom inset (navigation bar
  or keyboard) to the scrolling content as `contentPadding` (detail: bottom padding inside the scroll), so content
  scrolls under the navigation bar and the last item clears it. States that do not scroll pad by it.
- **A single `onEvent: (SearchEvent) -> Unit`** instead of one lambda per action: the signature stays stable as
  events are added, and it mirrors the ViewModel's single entry point.
- **Exhaustive `when (state.content)`** renders exactly one of TopRated / TooShort / Loading / Empty / Error / Success
  ([ux](../../conventions/ux.md)).
- **`LazyColumn` items keyed by id, with a `contentType`** (heading, row, credit): Compose keeps item state and
  animations correct when results change, and reuses a row's composition only for another row.
- **Rows are `clickable` with an `onClickLabel`** ("open details"): `clickable` already merges the row into one
  TalkBack node, which says "double-tap to open details"; no extra `semantics(mergeDescendants = true)`.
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
fun SearchRoute(onShowClick: (showId: Int, name: String) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = rememberScoutSnackbarState()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    ObserveEffects(viewModel.effect) { effect ->
        when (effect) {
            is SearchEffect.NavigateToDetail -> onShowClick(effect.showId, effect.name)
            // Its own coroutine: the snackbar waits until dismissed, the next effect must not.
            is SearchEffect.ShowMessage -> scope.launch { snackbar.show(resources.getString(effect.messageRes)) }
        }
    }
    SearchScreen(query = viewModel.query, state = state, onEvent = viewModel::onEvent, snackbarState = snackbar)
}

/**
 * Stateless rendering of [SearchState]. Previewable and UI-testable without DI. The field edits
 * [query] directly; every other user action is reported as a [SearchEvent].
 */
@Composable
internal fun SearchScreen(
    query: TextFieldState,
    state: SearchState,
    onEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // ScoutSearchField(
    //     state = query,                       // the ViewModel's TextFieldState: the field edits it
    //     onSearch = { onEvent(SearchEvent.Submitted) },
    //     placeholder = stringResource(R.string.search_placeholder),
    //     inputTransformation = SearchQueryCap // 100 characters while typing (the domain's cap)
    // )
    // when (state.content) {
    //     TopRated → heading + rows + TVMaze credit (hint if empty); TooShort → plural R.plurals.search_too_short;
    //     Loading → repeat(n) { ShowRowSkeleton() }; Empty → ScoutEmpty();
    //     is Error → ScoutError(content.error, onRetry = { onEvent(Retry) }); // no onBack: start screen
    //     is Success → LazyColumn(contentPadding = PaddingValues(bottom = bottomInset)) {
    //         items(shows, key = { it.id }, contentType = { ROW_TYPE }) { ShowRow(it) { onEvent(ShowClicked(it.id, it.name)) } }
    //     }
    // }   // inside ScoutScaffold { padding -> Column(Modifier.padding(padding.withoutBottom())) { … } },
    //     // bottomInset = padding.calculateBottomPadding(); Empty / Error / hint pad by it (they do not scroll)
}

/** Detail links: `ScoutLinkButton` opens the URL and reports a failure (no app for it) instead of crashing. */
@Composable
private fun Links(links: List<Pair<String, String>>, onEvent: (DetailEvent) -> Unit) {
    FlowRow {
        links.forEach { (label, url) ->
            ScoutLinkButton(text = label, url = url, onLinkError = { onEvent(DetailEvent.LinkFailed) }) // → snackbar
        }
    }
}
```
`ObserveEffects` lives in `:core:ui` (collects with `repeatOnLifecycle(STARTED)`; the handler is `(F) -> Unit`).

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
- External links: `ScoutLinkButton` turns `openUri` failures into a snackbar message, never a crash.
- `DetailRoute` hosts a `ScoutSnackbarState` and shows `DetailEffect.ShowMessage` once, in its own coroutine.

## How to test it
`SearchScreen` is exercised with previews and Compose UI tests by passing states directly; the full Route with Hilt
and MockWebServer is covered by the E2E flow search → list → detail ([test-e2e](../tests/test-e2e.md)). The Route's
effect handling is tested with a real ViewModel over fakes passed as `viewModel`: with the clock stopped
(`mainClock.autoAdvance = false`), a navigation sent after a message is delivered while the snackbar is still up.

## Common mistakes it prevents
- Screens that cannot be previewed or tested without a ViewModel and DI.
- Flows collected while the app is in the background.
- Navigation logic and back-stack access inside composables.
- List rows losing state or animating wrongly because items were not keyed.
- A navigation waiting seconds behind a snackbar.
- A list whose last item stops above the navigation bar, or hides behind it.
