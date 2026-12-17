package com.alvarorevilla.showscout.feature.shows.presentation.search.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutAsyncImage
import com.alvarorevilla.showscout.core.designsystem.component.ScoutRating
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSkeleton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.LARGE_FONT_SCALE
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.common.SkeletonLine
import com.alvarorevilla.showscout.feature.shows.presentation.common.genresText
import com.alvarorevilla.showscout.feature.shows.presentation.common.lineHeightOf
import com.alvarorevilla.showscout.feature.shows.presentation.common.readAsParts
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchEvent
import com.alvarorevilla.showscout.feature.shows.presentation.search.models.ShowUiModel
import com.alvarorevilla.showscout.feature.shows.presentation.search.screens.preview.PreviewRows

// Shared by ShowRow and ShowRowSkeleton, so the skeleton always has the row's shape.
private val PosterWidth = 56.dp
private val PosterHeight = 80.dp
private val PosterShape = RoundedCornerShape(4.dp)
private val HorizontalPadding = 16.dp
private val VerticalPadding = 8.dp
private val PosterToText = 16.dp
private val LineSpacing = 4.dp
private val NameBarHeight = 18.dp
private val LineBarHeight = 14.dp
private val RatingWidth = 40.dp
private const val NAME_MAX_LINES = 2
private const val NAME_WIDTH = 0.7f
private const val SUBTITLE_WIDTH = 0.5f

private const val ROW_TYPE = "row"

/** One merged TalkBack node; the poster is decorative because the name says it all. */
@Composable
private fun ShowRow(show: ShowUiModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(R.string.search_open_details),
                onClick = onClick
            )
            .padding(horizontal = HorizontalPadding, vertical = VerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(PosterToText),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScoutAsyncImage(
            url = show.posterUrl,
            contentDescription = null,
            modifier = Modifier
                .size(width = PosterWidth, height = PosterHeight)
                .clip(PosterShape)
        )
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            ScoutText(
                text = show.name,
                style = ScoutTheme.typography.titleMedium,
                maxLines = NAME_MAX_LINES,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = subtitleParts(show)
            if (subtitle.isNotEmpty()) {
                ScoutText(
                    text = subtitle.joinToString(PART_SEPARATOR),
                    modifier = Modifier.readAsParts(subtitle),
                    style = ScoutTheme.typography.bodyMedium,
                    color = ScoutTheme.colors.onSurfaceVariant,
                    maxLines = subtitleMaxLines(),
                    overflow = TextOverflow.Ellipsis
                )
            }
            show.rating?.let { ScoutRating(it) }
        }
    }
}

internal fun LazyListScope.showRows(shows: List<ShowUiModel>, onEvent: (SearchEvent) -> Unit) =
    items(shows, key = ShowUiModel::id, contentType = { ROW_TYPE }) { show ->
        ShowRow(show = show, onClick = { onEvent(SearchEvent.ShowClicked(show.id, show.name)) })
    }

/** [ShowRow]'s shape in gray bars, each as tall as the line it stands for. */
@Composable
internal fun ShowRowSkeleton(modifier: Modifier = Modifier) {
    val typography = ScoutTheme.typography
    val nameWidth = Modifier.fillMaxWidth(NAME_WIDTH)
    val subtitleWidth = Modifier.fillMaxWidth(SUBTITLE_WIDTH)
    val ratingWidth = Modifier.width(RatingWidth)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HorizontalPadding, vertical = VerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(PosterToText),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScoutSkeleton(Modifier.size(width = PosterWidth, height = PosterHeight))
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            SkeletonLine(lineHeightOf(typography.titleMedium), NameBarHeight, nameWidth)
            SkeletonLine(lineHeightOf(typography.bodyMedium), LineBarHeight, subtitleWidth)
            SkeletonLine(lineHeightOf(typography.bodySmall), LineBarHeight, ratingWidth)
        }
    }
}

@PreviewLightDark
@Composable
private fun ShowRowPreview() = ScoutTheme {
    Column {
        ShowRow(show = PreviewRows.first(), onClick = {})
        ShowRowSkeleton()
    }
}

@Composable
private fun subtitleParts(show: ShowUiModel): List<String> =
    listOfNotNull(show.year?.toString(), genresText(show.genres))

/** From [LARGE_FONT_SCALE] the subtitle wraps: one line would keep only a word or two. */
@Composable
private fun subtitleMaxLines(): Int =
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) Int.MAX_VALUE else 1
