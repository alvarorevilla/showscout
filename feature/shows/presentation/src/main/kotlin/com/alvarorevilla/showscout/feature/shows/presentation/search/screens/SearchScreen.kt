package com.alvarorevilla.showscout.feature.shows.presentation.search.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.alvarorevilla.showscout.feature.shows.presentation.search.BLANK_QUERY
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchContent
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchEffect
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchEvent
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchState
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchViewModel
import com.alvarorevilla.showscout.feature.shows.presentation.search.VISIBLE_ROWS
import com.alvarorevilla.showscout.feature.shows.presentation.search.components.AnnouncedList
import com.alvarorevilla.showscout.feature.shows.presentation.search.components.SearchQueryCap
import com.alvarorevilla.showscout.feature.shows.presentation.search.components.ShowRowSkeleton
import com.alvarorevilla.showscout.feature.shows.presentation.search.components.showRows
import com.alvarorevilla.showscout.feature.shows.presentation.search.contentFor
import com.alvarorevilla.showscout.feature.shows.presentation.search.models.ShowUiModel
import com.alvarorevilla.showscout.feature.shows.presentation.search.screens.preview.PreviewRows

/** TVMaze asks for a link back (data under CC BY-SA). */
private const val TVMAZE_URL = "https://www.tvmaze.com/"
private const val PREVIEW_QUERY = "from"
private const val PREVIEW_ONE_CHARACTER = "f"
private val ScreenPadding = 16.dp
private val HeadingPadding = 8.dp
private const val HEADER_KEY = "list_header"
private const val FOOTER_KEY = "list_footer"

// Content types, so a row's composition is never reused for the header or the footer.
private const val HEADER_TYPE = "header"
private const val FOOTER_TYPE = "footer"

@Composable
internal fun SearchRoute(
    onShowClick: (showId: Int, name: String) -> Unit,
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
        searchField = viewModel.searchField,
        state = state,
        onEvent = viewModel::onEvent,
        snackbarState = snackbar
    )
}

/**
 * Draws [SearchState.contentFor] the field's text, so no frame shows another text's content. See
 * decision "Content under the field".
 */
@Composable
internal fun SearchScreen(
    searchField: TextFieldState,
    state: SearchState,
    onEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarState: ScoutSnackbarState? = null
) {
    val content by remember(searchField, state) {
        derivedStateOf { state.contentFor(searchField.text) }
    }
    ScoutScaffold(
        modifier = modifier,
        topBar = { ScoutTopAppBar(title = stringResource(R.string.search_title)) },
        snackbarState = snackbarState
    ) { padding ->
        // Edge to edge: the list scrolls under the navigation bar, so the bottom inset goes inside.
        Column(Modifier.padding(framePadding(padding)).fillMaxSize()) {
            ScoutSearchField(
                state = searchField,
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
 * [bottomInset] is the lists' content padding and the other states' padding; the skeleton, like the
 * list, may run under the bar. See decision "Edge-to-edge lists".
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

        is SearchContent.Success -> ShowList(content.shows, onEvent, bottomInset, modifier)
    }
}

/** Both lists: the highly rated one adds its heading and the TVMaze credit its license asks for. */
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
        header?.let { item(key = HEADER_KEY, contentType = HEADER_TYPE) { it() } }
        showRows(shows, onEvent)
        footer?.let { content ->
            item(key = FOOTER_KEY, contentType = FOOTER_TYPE) {
                val footerModifier = Modifier.fillMaxWidth().padding(ScreenPadding)
                Box(footerModifier, contentAlignment = Alignment.Center) { content() }
            }
        }
    }
}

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

/** A polite live region: TalkBack reads it after the typed letter, focus stays on the field. */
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

/** Skeleton rows shaped like [ShowRow], read by TalkBack as one polite "Loading results". */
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
    SearchPreview(SearchContent.HighlyRated(PreviewRows), BLANK_QUERY)

@PreviewLightDark
@Composable
private fun SearchNoRatedShowsPreview() =
    SearchPreview(SearchContent.HighlyRated(emptyList()), BLANK_QUERY)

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
