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
  later `WhileSubscribed` stops the state's upstream and the ViewModel's `whileObserved(isReturning)` work (the reconnect
  watcher). Loads already started in `viewModelScope` are not stopped: they finish, and their result waits in the
  state ([base ViewModel](../archetype/base-mvi-viewmodel.md)).
- **Effects are collected by `ObserveEffects`** (`:core:ui`, `repeatOnLifecycle(STARTED)`) and translated into
  callbacks like `onShowClick`. The Route does not know about back stacks or keys; the feature's
  [navigation entries](navigation-entries.md) decide what a click means. The handler cannot suspend: a snackbar
  is shown in the Route's own scope (`rememberMessageShower`, `:core:ui`, shared by every Route), so a navigation
  sent after a message never waits for it.
- **Edge-to-edge lists:** the Screen pads by `padding.withoutBottom()` and gives the bottom inset (navigation bar
  or keyboard) to the scrolling content as `contentPadding` (detail: bottom padding inside the scroll), so content
  scrolls under the navigation bar and the last item clears it. The other states pad by it, outside their own
  scroll.
- **A single `onEvent: (SearchEvent) -> Unit`** instead of one lambda per action: the signature stays stable as
  events are added, and it mirrors the ViewModel's single entry point.
- **Exhaustive `when (content)`** (the body takes the content, not the whole state) renders exactly one of
  TopRated / TooShort / Loading / Empty / Error / Success ([ux](../../conventions/ux.md)).
- **`LazyColumn` items keyed by id, with a `contentType`** (heading, row, credit): Compose keeps item state and
  animations correct when results change, and reuses a row's composition only for another row. Both lists are one
  `ShowList` with an optional header and footer (the top-rated heading and the TVMaze credit). *Rejected:* one list
  composable per content (two copies of the lazy column) and an `isTopRated` switch (a boolean that changes the
  layout).
- **Only the field reads the text.** The body draws `state.content` as is: the ViewModel follows every edit through
  the field's `inputTransformation` in the same frame, so a keystroke recomposes the field, not the screen.
  *Rejected:* re-deriving the content from the field's text in composition.
- **Rows are `clickable` with an `onClickLabel`** ("open details"): `clickable` already merges the row into one
  TalkBack node, which says "double-tap to open details"; no extra `semantics(mergeDescendants = true)`.
- **The Route and the Screen are `internal`;** the module's public entry point is its navigation entries
  (`showsEntries`). The Route takes the ViewModel, which is `internal` with its results (decision "Internal results").

## Rules
- `internal fun XRoute(callbacks..., viewModel = hiltViewModel())`; `internal fun XScreen(state, onEvent, modifier, …)` (search also takes the field's `TextFieldState`, the snackbar state, the top-bar actions and the field's `inputTransformation`). Every composable takes `modifier: Modifier = Modifier`.
- The Screen never reads a ViewModel, `Flow` or `Context`-derived logic; it only renders `state`.
- Use `collectAsStateWithLifecycle`; collect effects with `ObserveEffects` and an exhaustive `when`.
- Strings from resources; images with `ScoutAsyncImage` (Coil painter with placeholder/error icons); only `Scout*` components, never `material3` directly; meaningful `contentDescription`.
- One `@Preview` per content state.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
/**
 * Stateful entry point: gets the ViewModel, collects state with the lifecycle and turns effects
 * into navigation and snackbars. No rendering logic.
 */
@Composable
internal fun SearchRoute(
    onShowClick: (showId: Int, name: String) -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = rememberScoutSnackbarState()
    val showMessage = rememberMessageShower(snackbar)
    ObserveEffects(viewModel.effect) { effect ->
        when (effect) {
            is SearchEffect.NavigateToDetail -> onShowClick(effect.showId, effect.name)
            is SearchEffect.ShowMessage -> showMessage(effect.messageRes)
        }
    }
    SearchScreen(
        query = viewModel.query,
        state = state,
        onEvent = viewModel::onEvent,
        snackbarState = snackbar,
        actions = actions,
        inputTransformation = viewModel.inputTransformation
    )
}

/**
 * Stateless rendering of [SearchState]: previewable and testable without DI. The field edits
 * [query] directly, through [inputTransformation] (the ViewModel's, which follows each edit; the
 * length cap alone without one); every other user action is reported as a [SearchEvent]. Only the
 * field reads [query]: the content is [SearchState.content] as is (the reducer already made it the
 * field's), so a keystroke recomposes the field, not the screen.
 */
@Composable
internal fun SearchScreen(
    query: TextFieldState,
    state: SearchState,
    onEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarState: ScoutSnackbarState? = null,
    actions: @Composable RowScope.() -> Unit = {},
    inputTransformation: InputTransformation = SearchQueryCap
) {
    ScoutScaffold(
        modifier = modifier,
        topBar = {
            ScoutTopAppBar(title = stringResource(R.string.search_title), actions = actions)
        },
        snackbarState = snackbarState
    ) { padding ->
        // Edge to edge: the list scrolls under the navigation bar, so the bottom inset goes inside
        // it.
        Column(Modifier.padding(padding.withoutBottom()).fillMaxSize()) {
            ScoutSearchField(
                state = query,
                onSearch = { onEvent(SearchEvent.Submitted) },
                placeholder = stringResource(R.string.search_placeholder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding)
                    .testTag(SearchTestTags.FIELD),
                inputTransformation = inputTransformation
            )
            SearchBody(
                content = state.content,
                onEvent = onEvent,
                bottomInset = padding.calculateBottomPadding()
            )
        }
    }
}

/**
 * The content under the field. [bottomInset] (navigation bar or keyboard) is the lists' content
 * padding; the other states (hint, empty, error) pad by it outside their own scroll, so they never
 * sit behind the bar or the keyboard.
 * The skeleton is decorative and may run under the bar, as the list it stands for does.
 */
@Composable
private fun SearchBody(
    content: SearchContent,
    onEvent: (SearchEvent) -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    val clearOfBar = modifier.padding(bottom = bottomInset)
    when (content) {
        is SearchContent.TopRated -> if (content.shows.isEmpty()) {
            NoRatedShowsContent(
                onLinkError = { onEvent(SearchEvent.LinkFailed) },
                modifier = clearOfBar
            )
        } else {
            ShowList(
                shows = content.shows,
                onEvent = onEvent,
                bottomInset = bottomInset,
                modifier = modifier,
                header = { TopRatedHeading() },
                footer = { Credit(onLinkError = { onEvent(SearchEvent.LinkFailed) }) }
            )
        }

        SearchContent.TooShort -> Hint(
            appPluralStringResource(
                R.plurals.search_too_short,
                SearchQuery.MIN_LENGTH,
                SearchQuery.MIN_LENGTH
            ),
            modifier = clearOfBar
        )

        SearchContent.Loading -> LoadingContent(modifier)

        is SearchContent.Empty -> ScoutEmpty(
            message = stringResource(R.string.search_empty, content.query),
            modifier = clearOfBar
        )

        is SearchContent.Error -> ScoutError(
            error = content.errorUi,
            onRetry = { onEvent(SearchEvent.Retry) },
            modifier = clearOfBar
            // No onBack: search is the start screen, so a GoBack error offers Retry.
        )

        // The results of a search: only the rows.
        is SearchContent.Success -> ShowList(content.shows, onEvent, bottomInset, modifier)
    }
}

/**
 * The rows of [shows], filling the screen under the field, with an optional [header] above them
 * and [footer] after them (the top-rated list: its heading, and the TVMaze credit its license
 * asks for). The bottom inset is the content padding, so the last item scrolls clear of the bar.
 * *Rejected:* one list composable per content, two copies of the same lazy column.
 */
@Composable
private fun ShowList(
    shows: List<ShowUiModel>,
    onEvent: (SearchEvent) -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null
) = AnnouncedList(shows.size, modifier) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(SearchTestTags.LIST),
        contentPadding = PaddingValues(bottom = bottomInset)
    ) {
        header?.let { item(key = HEADING_KEY, contentType = HEADING_TYPE) { it() } }
        showRows(shows, onEvent)
        footer?.let { content ->
            item(key = CREDIT_KEY, contentType = CREDIT_TYPE) {
                val footerModifier = Modifier.fillMaxWidth().padding(ScreenPadding)
                Box(footerModifier, contentAlignment = Alignment.Center) { content() }
            }
        }
    }
}

// AnnouncedList.kt (own file, internal)
/** "10 shows" as a polite live region, on a box around the list (the list changes on every scroll). */
@Composable
internal fun AnnouncedList(
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val description = appPluralStringResource(R.plurals.search_results_count, count, count)
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = description
            }
    ) { content() }
}

// ShowRow.kt: rows keyed by id, with a content type, so a row is never recycled into a heading.
internal fun LazyListScope.showRows(shows: List<ShowUiModel>, onEvent: (SearchEvent) -> Unit) =
    items(shows, key = ShowUiModel::id, contentType = { ROW_TYPE }) { show ->
        ShowRow(show = show, onClick = { onEvent(SearchEvent.ShowClicked(show.id, show.name)) })
    }

/** One preview per content state, light and dark. */
@PreviewLightDark
@Composable
private fun SearchSuccessPreview() = ScoutTheme {
    SearchScreen(
        TextFieldState(PREVIEW_QUERY),
        SearchState(query = SearchQuery.normalize(PREVIEW_QUERY), content = SearchContent.Success(PreviewRows)),
        onEvent = {}
    )
}
```
The detail follows the same shape: `DetailRoute(showId, title, onBack)` gets its ViewModel with assisted injection
(`hiltViewModel<DetailViewModel, DetailViewModel.Factory>(creationCallback = { it.create(showId) })`), and its links
are `ScoutLinkButton`s that report `DetailEvent.LinkFailed` (a snackbar) instead of crashing. They sit in the header
under the genres with `ScoutLinkButtonDefaults.StartAlignedContentPadding`, so they start where the header text starts;
the name is a heading only in the top bar.

`ObserveEffects` and `rememberMessageShower` live in `:core:ui` (effects collected with `repeatOnLifecycle(STARTED)`;
the handler is `(F) -> Unit`; a message runs in the Route's own coroutine).

### Test tags
UI and E2E tests find nodes through stable tags, never through display text that changes with the copy.
One `object` per screen, next to it, public because the E2E tests in `:app` read them:
```kotlin
/**
 * Stable identifiers for UI and E2E tests, independent of the copy. Public: the E2E tests in `:app`
 * read them.
 */
object SearchTestTags {
    const val FIELD = "search_field"
    const val LIST = "search_list"
    const val TOP_RATED_HEADING = "search_top_rated_heading"
}

object DetailTestTags {
    const val TITLE = "detail_title"
}
// usage: Modifier.testTag(SearchTestTags.FIELD)
```

## Errors and edge cases handled here
- Keyboard Search: hides the keyboard and sends `Submitted` (search now, no debounce).
- `ScoutError` shows Retry, or Back when the recovery is `GoBack`; network errors also say the app will retry when
  the connection returns.
- External links: `ScoutLinkButton` turns `openUri` failures into a snackbar message, never a crash.
- `DetailRoute` hosts a `ScoutSnackbarState` and shows `DetailEffect.ShowMessage` once, through `rememberMessageShower`.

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
