package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
import com.alvarorevilla.showscout.core.designsystem.component.rememberScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.component.withoutBottom
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.effect.ObserveEffects
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.core.ui.state.ScoutError
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_MARK
import com.alvarorevilla.showscout.feature.shows.presentation.common.localizedGenres
import kotlinx.coroutines.launch

// Shared by the header and its skeleton, so the skeleton has the header's shape.
private val ScreenPadding = 16.dp
private val SectionSpacing = 24.dp
private val LineSpacing = 4.dp
private val PosterWidth = 120.dp
private val PosterHeight = 176.dp
private val PosterShape = RoundedCornerShape(8.dp)

// Line heights of the text styles used by the header and sections (headlineSmall, titleMedium,
// bodyMedium), so each skeleton line occupies exactly the space of the real one.
private val TitleLineHeight = 32.dp
private val SectionLineHeight = 24.dp
private val BodyLineHeight = 20.dp
private val TitleBarHeight = 24.dp
private val BodyBarHeight = 14.dp
private val TitleBarWidth = 160.dp
private val SkeletonLineWidth = 96.dp
private const val SKELETON_SUMMARY_LINES = 3
private const val HEADER_LINES = 3
private const val SKELETON_WIDE_LINE = 0.9f

/**
 * Stateful entry point: the ViewModel for [showId] (assisted injection; one per back-stack entry,
 * cleared when the entry is popped), state with the lifecycle, and effects turned into navigation
 * and snackbars. No rendering logic.
 */
@Composable
internal fun DetailRoute(
    showId: Int,
    title: String,
    onBack: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel<DetailViewModel, DetailViewModel.Factory>(
        creationCallback = { factory -> factory.create(showId) }
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = rememberScoutSnackbarState()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    ObserveEffects(viewModel.effect) { effect ->
        when (effect) {
            DetailEffect.NavigateBack -> onBack()

            is DetailEffect.ShowMessage ->
                // Its own coroutine: the snackbar waits until dismissed, the next effect must not.
                scope.launch { snackbar.show(resources.getString(effect.messageRes)) }
        }
    }
    DetailScreen(
        title = title,
        state = state,
        onEvent = viewModel::onEvent,
        snackbarState = snackbar
    )
}

/**
 * Stateless rendering of [DetailState]; every user action is reported as a [DetailEvent]. [title] is
 * the name known from the tapped row: the top bar shows it until the loaded show's name is there.
 */
@Composable
internal fun DetailScreen(
    title: String,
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
                title = (content as? DetailContent.Success)?.show?.name ?: title,
                onBack = { onEvent(DetailEvent.BackClicked) }
            )
        },
        snackbarState = snackbarState
    ) { padding ->
        // Edge to edge: the content scrolls under the navigation bar, so the bottom inset goes inside
        // the scroll; the error, which does not scroll, pads by it.
        val bottomInset = padding.calculateBottomPadding()
        Box(Modifier.padding(padding.withoutBottom()).fillMaxSize()) {
            when (content) {
                // The first 150 ms: nothing, so a cached show appears without a skeleton flash.
                DetailContent.Starting -> Unit

                DetailContent.Loading -> DetailSkeleton()

                is DetailContent.Error -> ScoutError(
                    error = content.error,
                    onRetry = { onEvent(DetailEvent.Retry) },
                    modifier = Modifier.padding(bottom = bottomInset),
                    onBack = { onEvent(DetailEvent.BackClicked) }
                )

                is DetailContent.Success -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(ScreenPadding)
                        .padding(bottom = bottomInset),
                    verticalArrangement = Arrangement.spacedBy(SectionSpacing)
                ) {
                    val show = content.show
                    Header(show)
                    show.summary?.let { summary ->
                        Section(title = stringResource(R.string.detail_summary)) {
                            DetailText(summary)
                        }
                    }
                    DetailsSection(show)
                    Links(show, onLinkError = { onEvent(DetailEvent.LinkFailed) })
                }
            }
        }
    }
}

/**
 * Poster beside name, years, rating · network and genres: the important data fits on the first
 * screen, also in landscape and at 200 % font.
 */
@Composable
private fun Header(show: ShowDetailUiModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(ScreenPadding)) {
        ScoutAsyncImage(
            url = show.posterUrl,
            // Decorative: the name next to it says what it is.
            contentDescription = null,
            modifier = Modifier
                .size(width = PosterWidth, height = PosterHeight)
                .clip(PosterShape)
        )
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            ScoutText(
                text = show.name,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag(DetailTestTags.TITLE),
                style = ScoutTheme.typography.headlineSmall
            )
            // Years, rating · network and genres: one TalkBack item; the title stays its own heading.
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(LineSpacing)
            ) {
                show.years?.let { DetailText(secondary = true, text = it) }
                RatingAndNetwork(show)
                localizedGenres(show.genres)?.let { DetailText(secondary = true, text = it) }
            }
        }
    }
}

/** "★ 7.8 · MGM+"; the separator is visual only, TalkBack skips it. */
@Composable
private fun RatingAndNetwork(show: ShowDetailUiModel) {
    val rating = show.rating
    val network = show.network
    if (rating == null && network == null) return
    Row(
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
 * "Summary" heading and its text. Each bar sits in a box as tall as the real line (the text style's
 * line height), so nothing moves when the data replaces it. One "Loading show" node for TalkBack.
 */
@Composable
private fun DetailSkeleton() {
    val description = stringResource(R.string.detail_loading)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ScreenPadding)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(SectionSpacing)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(ScreenPadding)) {
            ScoutSkeleton(Modifier.size(width = PosterWidth, height = PosterHeight))
            Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
                SkeletonLine(
                    lineHeight = TitleLineHeight,
                    barHeight = TitleBarHeight,
                    width = TitleBarWidth
                )
                repeat(HEADER_LINES) {
                    SkeletonLine(lineHeight = BodyLineHeight, barHeight = BodyBarHeight)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            SkeletonLine(lineHeight = SectionLineHeight, barHeight = BodyBarHeight)
            // Lines of one paragraph: no spacing between them, as in the real text.
            Column {
                repeat(SKELETON_SUMMARY_LINES) {
                    SkeletonLine(
                        lineHeight = BodyLineHeight,
                        barHeight = BodyBarHeight,
                        fullWidth = true
                    )
                }
            }
        }
    }
}

/**
 * A grey bar vertically centred in a box as tall as one line of text: [width] for single values,
 * or the whole line ([fullWidth]) for paragraph text.
 */
@Composable
private fun SkeletonLine(
    lineHeight: Dp,
    barHeight: Dp,
    width: Dp = SkeletonLineWidth,
    fullWidth: Boolean = false
) {
    Box(Modifier.height(lineHeight), contentAlignment = Alignment.CenterStart) {
        ScoutSkeleton(
            (
                if (fullWidth) {
                    Modifier.fillMaxWidth(
                        SKELETON_WIDE_LINE
                    )
                } else {
                    Modifier.width(width)
                }
                ).height(barHeight)
        )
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
            DetailContent.Error(DataError.NotFound.toErrorUi())
        ),
        onEvent = {}
    )
}

@PreviewLightDark
@Composable
private fun DetailContentPreview() = ScoutTheme {
    DetailScreen(PreviewShow.name, DetailState(DetailContent.Success(PreviewShow)), onEvent = {})
}
