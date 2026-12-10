package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.common.localizedGenres

// Shared by ShowRow and ShowRowSkeleton, so the skeleton always has the row's shape.
private val PosterWidth = 56.dp
private val PosterHeight = 80.dp
private val PosterShape = RoundedCornerShape(4.dp)
private val HorizontalPadding = 16.dp
private val VerticalPadding = 8.dp
private val PosterToText = 16.dp
private val LineSpacing = 4.dp
private val TitleHeight = 18.dp
private val LineHeight = 14.dp
private val RatingWidth = 40.dp
private const val TITLE_MAX_LINES = 2
private const val TITLE_WIDTH = 0.7f
private const val SUBTITLE_WIDTH = 0.5f

/**
 * One search result: poster, name, "year · genres" and rating. `clickable` makes it one merged node
 * for TalkBack (name, subtitle, "Rating 7.8"), announced as "double-tap to open details"; the poster
 * is decorative because the name says it all.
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
            subtitle(show)?.let {
                ScoutText(
                    text = it,
                    style = ScoutTheme.typography.bodyMedium,
                    color = ScoutTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            show.rating?.let { ScoutRating(it) }
        }
    }
}

/**
 * Loading version of [ShowRow]: a grey block where each element of the row goes, with the same
 * sizes and paddings. Accessibility is set by the list that repeats it (one "Loading" node).
 */
@Composable
internal fun ShowRowSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HorizontalPadding, vertical = VerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(PosterToText),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScoutSkeleton(Modifier.size(width = PosterWidth, height = PosterHeight))
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            ScoutSkeleton(Modifier.fillMaxWidth(TITLE_WIDTH).height(TitleHeight))
            ScoutSkeleton(Modifier.fillMaxWidth(SUBTITLE_WIDTH).height(LineHeight))
            ScoutSkeleton(Modifier.width(RatingWidth).height(LineHeight))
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

/** "2022 · Drama, Horror" in the user's language; `null` when there is neither year nor genre. */
@Composable
private fun subtitle(show: ShowUiModel): String? =
    listOfNotNull(show.year?.toString(), localizedGenres(show.genres))
        .takeIf { it.isNotEmpty() }
        ?.joinToString(PART_SEPARATOR)
