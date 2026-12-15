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
- **Edge-to-edge lists:** the Screen pads by `framePadding(padding)` and gives the bottom inset (navigation bar
  or keyboard) to the scrolling content as `contentPadding` (detail: bottom padding inside the scroll), so content
  scrolls under the navigation bar and the last item clears it. The other states pad by it, outside their own
  scroll.
- **A single `onEvent: (SearchEvent) -> Unit`** instead of one lambda per action: the signature stays stable as
  events are added, and it mirrors the ViewModel's single entry point.
- **Exhaustive `when (content)`** (the body takes the content, not the whole state) renders exactly one of
  HighlyRated / TooShort / Loading / Empty / Error / Success ([ux](../../conventions/ux.md)).
- **`LazyColumn` items keyed by id, with a `contentType`** (heading, row, credit): Compose keeps item state and
  animations correct when results change, and reuses a row's composition only for another row. Both lists are one
  `ShowList` with an optional header and footer (the highly rated heading and the TVMaze credit). *Rejected:* one list
  composable per content (two copies of the lazy column) and an `isHighlyRated` switch (a boolean that changes the
  layout).
- **The content is the field's text's, in every frame.** The body draws `SearchState.contentFor(field text)` through
  a `derivedStateOf`: the reducer's content when it belongs to the field's text, else the waiting content. The
  ViewModel follows a write at the snapshot apply, a frame after the field can draw it, and the clear button, undo
  and programmatic writes pass no edit hook; this check covers them all and recomposes the content only when its
  answer changes. *Rejected:* following edits from the field's `InputTransformation` (before the commit, not for every
  write); reading the text in composition without `derivedStateOf` (the screen recomposed per keystroke).
- **Rows are `clickable` with an `onClickLabel`** ("open details"): `clickable` already merges the row into one
  TalkBack node, which says "double-tap to open details"; no extra `semantics(mergeDescendants = true)`.
- **The Route and the Screen are `internal`;** the module's public entry point is its navigation entries
  (`showsEntries`). The Route takes the ViewModel, which is `internal` with its results (decision "Internal results").

## Rules
- `internal fun XRoute(callbacks..., viewModel = hiltViewModel())`; `internal fun XScreen(state, onEvent, modifier, …)` (search also takes the field's `TextFieldState`, the snackbar state, and the top-bar actions; the field's cap is always `SearchQueryCap`). Every composable takes `modifier: Modifier = Modifier`.
- The Screen never reads a ViewModel, `Flow` or `Context`-derived logic; it only renders `state`.
- Use `collectAsStateWithLifecycle`; collect effects with `ObserveEffects` and an exhaustive `when`.
- Strings from resources; images with `ScoutAsyncImage` (Coil painter with placeholder/error icons); only `Scout*` components, never `material3` directly; meaningful `contentDescription`.
- One `@Preview` per content state.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
/** TVMaze asks for a link back (data under CC BY-SA). */
private const val TVMAZE_URL = "https://www.tvmaze.com/"
private const val PREVIEW_QUERY = "from"
private const val NO_TEXT = ""
private const val PREVIEW_ONE_CHARACTER = "f"
private val ScreenPadding = 16.dp
private val HeadingPadding = 8.dp
private const val HEADING_KEY = "highly_rated_heading"
private const val CREDIT_KEY = "tvmaze_credit"

// Content types of the list items: the lazy list reuses an item's composition only for one of the
// same type, so a row is never recycled into the heading or the credit.
private const val HEADING_TYPE = "heading"
private const val CREDIT_TYPE = "credit"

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
            is SearchEffect.DisplayMessage -> showMessage(effect.messageRes)
        }
    }
    SearchScreen(
        query = viewModel.query,
        state = state,
        onEvent = viewModel::onEvent,
        snackbarState = snackbar,
        actions = actions
    )
}

/**
 * Stateless rendering of [SearchState]: previewable and testable without DI. The field edits
 * [query] directly, capped by [SearchQueryCap]; every other user action is reported as a
 * [SearchEvent].
 *
 * The content is [SearchState.contentFor] the field's text: the reducer's content when it belongs
 * to that text, else the waiting one. The ViewModel follows a write at the snapshot apply, which
 * can come a frame after the field draws it, and the clear button, undo and programmatic writes
 * never pass through an edit hook; this check is the one guarantee that no frame draws another
 * text's content, whatever wrote the field. A `derivedStateOf`, so a keystroke recomposes the
 * content only when the check's answer changes, not on every character. *Rejected:* following
 * each edit from the field's `InputTransformation` (runs before the edit commits and misses those
 * writes); routing the clear button through the ViewModel (undo and programmatic writes would still
 * need this check, and the field would get a second write path).
 */
@Composable
internal fun SearchScreen(
    query: TextFieldState,
    state: SearchState,
    onEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarState: ScoutSnackbarState? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val content by remember(query, state) { derivedStateOf { state.contentFor(query.text) } }
    ScoutScaffold(
        modifier = modifier,
        topBar = {
            ScoutTopAppBar(title = stringResource(R.string.search_title), actions = actions)
        },
        snackbarState = snackbarState
    ) { padding ->
        // Edge to edge: the list scrolls under the navigation bar, so the bottom inset goes inside
        // it.
        Column(Modifier.padding(framePadding(padding)).fillMaxSize()) {
            ScoutSearchField(
                state = query,
                onSearch = { onEvent(SearchEvent.Submitted) },
                placeholder = stringResource(R.string.search_placeholder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding)
                    .testTag(SearchTestTags.FIELD),
                inputTransformation = SearchQueryCap
            )
            SearchBody(
                content = content,
                isOffline = state.isOffline,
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
 * [isOffline] decides whether a network error says it retries by itself.
 */
@Composable
private fun SearchBody(
    content: SearchContent,
    isOffline: Boolean,
    onEvent: (SearchEvent) -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    val clearOfBar = modifier.padding(bottom = bottomInset)
    when (content) {
        is SearchContent.HighlyRated -> if (content.shows.isEmpty()) {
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
                header = { HighlyRatedHeading() },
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
            isOffline = isOffline,
            onRetry = { onEvent(SearchEvent.RetryClicked) },
            modifier = clearOfBar
            // No onBack: search is the start screen, so a GoBack error offers Retry.
        )

        // The results of a search: only the rows.
        is SearchContent.Success -> ShowList(content.shows, onEvent, bottomInset, modifier)
    }
}

/**
 * The rows of [shows], filling the screen under the field, with an optional [header] above them
 * and [footer] after them (the highly rated list: its heading, and the TVMaze credit its license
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
        modifier = Modifier.fillMaxSize(),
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

/** What the highly rated list is, above its rows. */
@Composable
private fun HighlyRatedHeading(modifier: Modifier = Modifier) = ScoutSectionTitle(
    text = stringResource(R.string.search_highly_rated),
    modifier = modifier
        .padding(horizontal = ScreenPadding, vertical = HeadingPadding)
        .testTag(SearchTestTags.HIGHLY_RATED_HEADING)
)

@Composable
private fun Credit(onLinkError: () -> Unit, modifier: Modifier = Modifier) = ScoutLinkButton(
    text = stringResource(R.string.search_credit),
    url = TVMAZE_URL,
    onLinkError = onLinkError,
    modifier = modifier
)

/**
 * No rated show to list: what to do, and the TVMaze credit. The hint pads itself, as the too-short
 * one does, so it sits in the same place; only the credit needs the screen padding.
 */
@Composable
private fun NoRatedShowsContent(onLinkError: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Hint(stringResource(R.string.search_no_rated_shows_hint))
        Credit(onLinkError, Modifier.padding(ScreenPadding))
    }
}

/**
 * Why there is nothing to list. It replaces the content as the user types, so it is a polite live
 * region (as errors and "No results" are): TalkBack reads it after the typed letter, without moving
 * focus off the field.
 */
@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(ScreenPadding), contentAlignment = Alignment.Center) {
        ScoutText(
            text = text,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = ScoutTheme.typography.bodyLarge,
            color = ScoutTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Skeleton rows shaped like [ShowRow]; one "Loading results" node for TalkBack, a polite live
 * region as the hint is: it replaces the content as the user types, so it is said without moving
 * focus.
 */
@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.search_loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            }
    ) {
        // No spacing of its own: the real list has none, so rows land where the skeleton was.
        repeat(VISIBLE_ROWS) { ShowRowSkeleton() }
    }
}

/**
 * One preview: [content] for [text], under a field showing it, as on screen.
 */
@Composable
private fun SearchPreview(content: SearchContent, text: String = PREVIEW_QUERY) = ScoutTheme {
    SearchScreen(
        TextFieldState(text),
        SearchState(query = SearchQuery.normalize(text), content = content),
        onEvent = {}
    )
}

@PreviewLightDark
@Composable
private fun SearchHighlyRatedPreview() =
    SearchPreview(SearchContent.HighlyRated(PreviewRows), NO_TEXT)

@PreviewLightDark
@Composable
private fun SearchNoRatedShowsPreview() =
    SearchPreview(SearchContent.HighlyRated(emptyList()), NO_TEXT)

@PreviewLightDark
@Composable
private fun SearchTooShortPreview() = SearchPreview(SearchContent.TooShort, PREVIEW_ONE_CHARACTER)

@PreviewLightDark
@Composable
private fun SearchLoadingPreview() = SearchPreview(SearchContent.Loading)

@PreviewLightDark
@Composable
private fun SearchEmptyPreview() = SearchPreview(SearchContent.Empty(PREVIEW_QUERY))

@PreviewLightDark
@Composable
private fun SearchErrorPreview() = SearchPreview(SearchContent.Error(DataError.Network))

@PreviewLightDark
@Composable
private fun SearchSuccessPreview() = SearchPreview(SearchContent.Success(PreviewRows))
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
One `object` per screen, next to it, public because the E2E tests in `:app` read them; a node gets a tag only when a
test reads it:
```kotlin
// :feature:shows:presentation · SearchTestTags.kt
/**
 * Stable identifiers for the nodes tests find, independent of the copy: only nodes a test reads get
 * one. Public because the E2E tests in `:app`, another module, read both (this module's own tests
 * would need no more than `internal`). *Rejected:* finding nodes by their text (a copy change
 * would break the tests).
 */
public object SearchTestTags {
    public const val FIELD: String = "search_field"
    public const val HIGHLY_RATED_HEADING: String = "search_highly_rated_heading"
}

// :feature:shows:presentation · DetailTestTags.kt
/**
 * Stable identifiers for UI and E2E tests, independent of the copy. Public: the E2E tests in `:app`
 * read them.
 */
public object DetailTestTags {
    public const val NAME: String = "detail_name"
}
```

## Errors and edge cases handled here
- Keyboard Search: hides the keyboard and sends `Submitted` (search now, no debounce).
- `ScoutError` shows Retry, or Back when the recovery is `GoBack`; network errors also say the app will retry when
  the connection returns.
- External links: `ScoutLinkButton` turns `openUri` failures into a snackbar message, never a crash.
- `DetailRoute` hosts a `ScoutSnackbarState` and shows `DetailEffect.DisplayMessage` once, through `rememberMessageShower`.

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
