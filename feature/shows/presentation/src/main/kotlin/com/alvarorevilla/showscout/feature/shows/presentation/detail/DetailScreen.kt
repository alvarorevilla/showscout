package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.component.ScoutAsyncImage
import com.alvarorevilla.showscout.core.designsystem.component.ScoutRating
import com.alvarorevilla.showscout.core.designsystem.component.ScoutScaffold
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSkeleton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTopAppBar
import com.alvarorevilla.showscout.core.designsystem.component.framePadding
import com.alvarorevilla.showscout.core.designsystem.component.rememberScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.effect.ObserveEffects
import com.alvarorevilla.showscout.core.ui.effect.rememberMessageShower
import com.alvarorevilla.showscout.core.ui.state.ScoutError
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_MARK
import com.alvarorevilla.showscout.feature.shows.presentation.common.SkeletonLine
import com.alvarorevilla.showscout.feature.shows.presentation.common.genresText
import com.alvarorevilla.showscout.feature.shows.presentation.common.lineHeightOf

// Shared by the header and its skeleton, so the skeleton has the header's shape.
private val ScreenPadding = 16.dp
private val SectionSpacing = 24.dp
private val LineSpacing = 4.dp
private val PosterToText = 16.dp
private val PosterWidth = 120.dp
private val PosterHeight = 176.dp
private val PosterShape = RoundedCornerShape(8.dp)

private val NameBarHeight = 24.dp
private val BodyBarHeight = 14.dp
private val NameBarWidth = 160.dp
private val SkeletonLineWidth = 96.dp
private const val SKELETON_SUMMARY_LINES = 3
private const val HEADER_LINES = 3
private const val SKELETON_WIDE_LINE = 0.9f
private val ValueLineWidth = Modifier.width(SkeletonLineWidth)
private val ParagraphLineWidth = Modifier.fillMaxWidth(SKELETON_WIDE_LINE)

/**
 * Stateful entry point: the ViewModel for [showId] (assisted injection; one per back-stack entry,
 * cleared when the entry is popped), state with the lifecycle, and effects turned into navigation
 * and snackbars. No rendering logic.
 */
@Composable
internal fun DetailRoute(
    showId: Int,
    knownName: String,
    onBack: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel<DetailViewModel, DetailViewModel.Factory>(
        creationCallback = { factory -> factory.create(showId) }
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = rememberScoutSnackbarState()
    val showMessage = rememberMessageShower(snackbar)
    ObserveEffects(viewModel.effect) { effect ->
        when (effect) {
            DetailEffect.NavigateBack -> onBack()
            is DetailEffect.DisplayMessage -> showMessage(effect.messageRes)
        }
    }
    DetailScreen(
        knownName = knownName,
        state = state,
        onEvent = viewModel::onEvent,
        snackbarState = snackbar
    )
}

/**
 * Stateless rendering of [DetailState]; every user action is reported as a [DetailEvent].
 * [knownName] is the name known from the tapped row: the top bar shows it until the loaded show's
 * name is there.
 */
@Composable
internal fun DetailScreen(
    knownName: String,
    state: DetailState,
    onEvent: (DetailEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarState: ScoutSnackbarState? = null
) {
    val content = state.content
    ScoutScaffold(
        modifier = modifier,
        topBar = {
            ScoutTopAppBar(
                title = (content as? DetailContent.Success)?.show?.name ?: knownName,
                onBack = { onEvent(DetailEvent.BackClicked) }
            )
        },
        snackbarState = snackbarState
    ) { padding ->
        // Edge to edge: the content scrolls under the navigation bar, so the bottom inset goes
        // inside the scroll; the error pads by it outside its own scroll.
        val bottomInset = padding.calculateBottomPadding()
        Box(Modifier.padding(framePadding(padding)).fillMaxSize()) {
            when (content) {
                // The loading delay: nothing, so a cached show appears without a skeleton flash.
                DetailContent.Starting -> Unit

                DetailContent.Loading -> DetailSkeleton()

                is DetailContent.Error -> ScoutError(
                    error = content.errorUi,
                    isOffline = state.isOffline,
                    onRetry = { onEvent(DetailEvent.RetryClicked) },
                    modifier = Modifier.padding(bottom = bottomInset),
                    onBack = { onEvent(DetailEvent.BackClicked) }
                )

                is DetailContent.Success -> DetailBody(
                    show = content.show,
                    onLinkError = { onEvent(DetailEvent.LinkFailed) },
                    bottomInset = bottomInset
                )
            }
        }
    }
}

/**
 * The loaded show: header, summary and details, scrolling edge to edge, so [bottomInset] pads the
 * end of the scroll, not the screen.
 */
@Composable
private fun DetailBody(
    show: ShowDetailUiModel,
    onLinkError: () -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(ScreenPadding)
            .padding(bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing)
    ) {
        Header(show, onLinkError = onLinkError)
        show.summary?.let { summary -> SummarySection(summary) }
        DetailsSection(show)
    }
}

/** The show's summary under its heading. */
@Composable
private fun SummarySection(summary: String, modifier: Modifier = Modifier) =
    Section(title = stringResource(R.string.detail_summary), modifier = modifier) {
        DetailText(summary)
    }

/**
 * Poster beside name, years, rating · network, genres and the links: the important data fits on
 * the first screen, also in landscape and at 200 % font. The links start where the text above
 * them starts. *Rejected:* the links at the end of the screen, below the details, where they
 * would be found only by scrolling.
 */
@Composable
private fun Header(
    show: ShowDetailUiModel,
    onLinkError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(PosterToText)) {
        ScoutAsyncImage(
            url = show.posterUrl,
            // Decorative: the name next to it says what it is.
            contentDescription = null,
            modifier = Modifier
                .size(width = PosterWidth, height = PosterHeight)
                .clip(PosterShape)
        )
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            // Not a heading: the top bar's title already is, and TalkBack's heading list would
            // have the name twice.
            ScoutText(
                text = show.name,
                modifier = Modifier.testTag(DetailTestTags.NAME),
                style = ScoutTheme.typography.headlineSmall
            )
            // Years, rating · network and genres: one TalkBack item; the name stays its own item.
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(LineSpacing)
            ) {
                show.years?.let { DetailText(secondary = true, text = yearsText(it)) }
                RatingAndNetwork(show)
                genresText(show.genres)?.let { DetailText(secondary = true, text = it) }
            }
            Links(show, onLinkError)
        }
    }
}

/** "★ 7.8 · MGM+"; the separator is visual only, TalkBack skips it. */
@Composable
private fun RatingAndNetwork(show: ShowDetailUiModel, modifier: Modifier = Modifier) {
    val rating = show.rating
    val network = show.network
    if (rating == null && network == null) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LineSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        rating?.let { ScoutRating(it, style = ScoutTheme.typography.bodyMedium) }
        if (rating != null && network != null) {
            ScoutText(
                text = PART_MARK,
                modifier = Modifier.clearAndSetSemantics {},
                style = ScoutTheme.typography.bodyMedium,
                color = ScoutTheme.colors.onSurfaceVariant
            )
        }
        network?.let { DetailText(secondary = true, text = it) }
    }
}

/**
 * Loading version of the detail, line for line: the header's poster and its four lines, then the
 * "Summary" heading and its text. Each bar sits in a box as tall as the real line (the line height
 * of the text style it stands for, read from the theme), so nothing moves when the data replaces
 * it. One "Loading show" node for TalkBack, a polite live region as in search: it replaces the
 * content without moving focus, so TalkBack says it on its own.
 */
@Composable
private fun DetailSkeleton(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.detail_loading)
    val typography = ScoutTheme.typography
    val nameLine = lineHeightOf(typography.headlineSmall)
    val sectionLine = lineHeightOf(typography.titleMedium)
    val bodyLine = lineHeightOf(typography.bodyMedium)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(ScreenPadding)
            .clearAndSetSemantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = description
            },
        verticalArrangement = Arrangement.spacedBy(SectionSpacing)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(PosterToText)) {
            ScoutSkeleton(Modifier.size(width = PosterWidth, height = PosterHeight))
            Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
                SkeletonLine(nameLine, NameBarHeight, Modifier.width(NameBarWidth))
                repeat(HEADER_LINES) { SkeletonLine(bodyLine, BodyBarHeight, ValueLineWidth) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            SkeletonLine(sectionLine, BodyBarHeight, ValueLineWidth)
            // Lines of one paragraph: no spacing between them, as in the real text.
            Column {
                repeat(SKELETON_SUMMARY_LINES) {
                    SkeletonLine(bodyLine, BodyBarHeight, ParagraphLineWidth)
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DetailLoadingPreview() = ScoutTheme {
    DetailScreen(PreviewShow.name, DetailState(DetailContent.Loading), onEvent = {})
}

@PreviewLightDark
@Composable
private fun DetailErrorPreview() = ScoutTheme {
    DetailScreen(
        PreviewShow.name,
        DetailState(
            DetailContent.Error(DataError.NotFound)
        ),
        onEvent = {}
    )
}

@PreviewLightDark
@Composable
private fun DetailContentPreview() = ScoutTheme {
    DetailScreen(PreviewShow.name, DetailState(DetailContent.Success(PreviewShow)), onEvent = {})
}
