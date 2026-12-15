package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.component.ScoutLinkButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutScaffold
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSearchField
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSectionTitle
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTopAppBar
import com.alvarorevilla.showscout.core.designsystem.component.framePadding
import com.alvarorevilla.showscout.core.designsystem.component.rememberScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.locale.appPluralStringResource
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.effect.ObserveEffects
import com.alvarorevilla.showscout.core.ui.effect.rememberMessageShower
import com.alvarorevilla.showscout.core.ui.state.ScoutEmpty
import com.alvarorevilla.showscout.core.ui.state.ScoutError
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.presentation.R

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
