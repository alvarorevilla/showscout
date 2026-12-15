package com.alvarorevilla.showscout.feature.shows.presentation.search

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

// Shared by ShowRow and ShowRowSkeleton, so the skeleton always has the row's shape.
private val PosterWidth = 56.dp
private val PosterHeight = 80.dp
private val PosterShape = RoundedCornerShape(4.dp)
private val HorizontalPadding = 16.dp
private val VerticalPadding = 8.dp
private val PosterToText = 16.dp
private val LineSpacing = 4.dp
private val TitleBarHeight = 18.dp
private val LineBarHeight = 14.dp
private val RatingWidth = 40.dp
private const val TITLE_MAX_LINES = 2
private const val TITLE_WIDTH = 0.7f
private const val SUBTITLE_WIDTH = 0.5f

/** Content type of the rows: a row is only recycled into another row, never a heading. */
private const val ROW_TYPE = "row"

/**
 * One row of the search or highly rated list: poster, name, "year · genres" and rating. `clickable`
 * makes it one merged node for TalkBack (name, subtitle, "Rating 7.8 out of 10"), announced as
 * "double-tap to open details"; the poster is decorative because the name says it all.
 */
@Composable
internal fun ShowRow(show: ShowUiModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
                maxLines = TITLE_MAX_LINES,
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

/** One [ShowRow] per show, keyed by id (search and highly rated lists); a tap opens its detail. */
internal fun LazyListScope.showRows(shows: List<ShowUiModel>, onEvent: (SearchEvent) -> Unit) =
    items(shows, key = ShowUiModel::id, contentType = { ROW_TYPE }) { show ->
        ShowRow(show = show, onClick = { onEvent(SearchEvent.ShowClicked(show.id, show.name)) })
    }

/**
 * Loading version of [ShowRow]: a gray block where each element of the row goes, with the same
 * sizes and paddings; each bar sits in a box as tall as the line it stands for (title, subtitle,
 * rating), read from the theme's type scale. Accessibility is set by the list that repeats it (one
 * "Loading results" node).
 */
@Composable
internal fun ShowRowSkeleton(modifier: Modifier = Modifier) {
    val typography = ScoutTheme.typography
    val titleWidth = Modifier.fillMaxWidth(TITLE_WIDTH)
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
            SkeletonLine(lineHeightOf(typography.titleMedium), TitleBarHeight, titleWidth)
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

/**
 * "2022" and "Drama, Horror", shown as "2022 · Drama, Horror"; empty when there is neither year nor
 * genre, so the line is hidden.
 */
@Composable
private fun subtitleParts(show: ShowUiModel): List<String> =
    listOfNotNull(show.year?.toString(), genresText(show.genres))

/**
 * One line for the subtitle, cut with an ellipsis; from [LARGE_FONT_SCALE] it wraps instead, since
 * one line would keep only its first word or two.
 */
@Composable
private fun subtitleMaxLines(): Int =
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) Int.MAX_VALUE else 1
