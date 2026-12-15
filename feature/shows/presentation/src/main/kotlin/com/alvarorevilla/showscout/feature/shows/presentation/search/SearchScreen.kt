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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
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
import com.alvarorevilla.showscout.core.designsystem.component.rememberScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.component.withoutBottom
import com.alvarorevilla.showscout.core.designsystem.locale.appPluralStringResource
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.effect.ObserveEffects
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.core.ui.state.ScoutEmpty
import com.alvarorevilla.showscout.core.ui.state.ScoutError
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.R
import kotlinx.coroutines.launch

/** TVMaze asks for a link back (data under CC BY-SA). */
private const val TVMAZE_URL = "https://www.tvmaze.com/"
private const val PREVIEW_QUERY = "from"
private const val NO_TEXT = ""
private const val PREVIEW_ONE_CHARACTER = "f"
private val ScreenPadding = 16.dp
private val HeadingPadding = 8.dp
private const val HEADING_KEY = "top_rated_heading"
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
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    ObserveEffects(viewModel.effect) { effect ->
        when (effect) {
            is SearchEffect.NavigateToDetail -> onShowClick(effect.showId, effect.name)

            is SearchEffect.ShowMessage ->
                // Its own coroutine: the snackbar waits until dismissed, the next effect must not.
                scope.launch { snackbar.show(resources.getString(effect.messageRes)) }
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
 * [query] directly; every other user action is reported as a [SearchEvent].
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
                inputTransformation = SearchQueryCap
            )
            SearchBody(
                // Read in composition, so the content and the field change in the same frame.
                content = state.contentFor(query.text),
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
private fun SearchBody(content: SearchContent, onEvent: (SearchEvent) -> Unit, bottomInset: Dp) {
    val clearOfBar = Modifier.padding(bottom = bottomInset)
    when (content) {
        is SearchContent.TopRated -> if (content.shows.isEmpty()) {
            NoRatedShowsContent(
                onLinkError = { onEvent(SearchEvent.LinkFailed) },
                modifier = clearOfBar
            )
        } else {
            TopRatedList(content.shows, onEvent, bottomInset)
        }

        SearchContent.TooShort -> Hint(
            appPluralStringResource(
                R.plurals.search_too_short,
                SearchShowsUseCase.MIN_QUERY_LENGTH,
                SearchShowsUseCase.MIN_QUERY_LENGTH
            ),
            modifier = clearOfBar
        )

        SearchContent.Loading -> LoadingContent()

        is SearchContent.Empty -> ScoutEmpty(
            message = stringResource(R.string.search_empty, content.query),
            modifier = clearOfBar
        )

        is SearchContent.Error -> ScoutError(
            error = content.error,
            onRetry = { onEvent(SearchEvent.Retry) },
            modifier = clearOfBar
            // No onBack: search is the start screen, so a GoBack error offers Retry.
        )

        is SearchContent.Success -> ResultList(content.shows, onEvent, bottomInset)
    }
}

/**
 * The start screen's list: a heading that says what it is, the rows and, at its end, the TVMaze
 * credit (link required by its license).
 */
@Composable
private fun TopRatedList(
    shows: List<ShowUiModel>,
    onEvent: (SearchEvent) -> Unit,
    bottomInset: Dp
) = AnnouncedList(shows.size) {
    LazyColumn(listModifier, contentPadding = PaddingValues(bottom = bottomInset)) {
        item(key = HEADING_KEY, contentType = HEADING_TYPE) {
            ScoutSectionTitle(
                text = stringResource(R.string.search_top_rated),
                modifier = Modifier
                    .padding(horizontal = ScreenPadding, vertical = HeadingPadding)
                    .testTag(SearchTestTags.TOP_RATED_HEADING)
            )
        }
        showRows(shows, onEvent)
        item(key = CREDIT_KEY, contentType = CREDIT_TYPE) {
            val creditModifier = Modifier.fillMaxWidth().padding(ScreenPadding)
            Box(creditModifier, contentAlignment = Alignment.Center) {
                Credit(onLinkError = { onEvent(SearchEvent.LinkFailed) })
            }
        }
    }
}

/** The results of a search: only the rows. */
@Composable
private fun ResultList(shows: List<ShowUiModel>, onEvent: (SearchEvent) -> Unit, bottomInset: Dp) =
    AnnouncedList(shows.size) {
        LazyColumn(listModifier, contentPadding = PaddingValues(bottom = bottomInset)) {
            showRows(shows, onEvent)
        }
    }

/** Both lists fill the screen under the field; their content padding is the bottom inset. */
private val listModifier = Modifier.fillMaxSize().testTag(SearchTestTags.LIST)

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
 * Skeleton rows shaped like [ShowRow]; one "Loading results" node for TalkBack, a polite live region
 * as the hint is: it replaces the content as the user types, so it is said without moving focus.
 */
@Composable
private fun LoadingContent() {
    val description = stringResource(R.string.search_loading)
    Column(
        modifier = Modifier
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
    SearchScreen(TextFieldState(text), SearchState(query = text, content = content), onEvent = {})
}

@PreviewLightDark
@Composable
private fun SearchTopRatedPreview() = SearchPreview(SearchContent.TopRated(PreviewRows), NO_TEXT)

@PreviewLightDark
@Composable
private fun SearchNoRatedShowsPreview() =
    SearchPreview(SearchContent.TopRated(emptyList()), NO_TEXT)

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
private fun SearchErrorPreview() = SearchPreview(SearchContent.Error(DataError.Network.toErrorUi()))

@PreviewLightDark
@Composable
private fun SearchSuccessPreview() = SearchPreview(SearchContent.Success(PreviewRows))
