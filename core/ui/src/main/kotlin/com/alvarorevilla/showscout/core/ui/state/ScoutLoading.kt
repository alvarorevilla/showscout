package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSkeleton
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.R

private const val ROWS = 6
private const val TITLE_WIDTH = 0.6f
private const val SUBTITLE_WIDTH = 0.4f
private val ScreenPadding = 16.dp
private val RowSpacing = 16.dp
private val LineSpacing = 8.dp
private val PosterWidth = 56.dp
private val PosterHeight = 80.dp
private val TitleHeight = 16.dp
private val SubtitleHeight = 14.dp

/**
 * Loading state: skeleton rows with the shape of a result row (poster, title, subtitle), so the
 * layout does not jump when results arrive. TalkBack reads one "Loading" node, not the blocks.
 */
@Composable
fun ScoutLoading(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.state_loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(ScreenPadding)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(RowSpacing)
    ) {
        repeat(ROWS) { SkeletonRow() }
    }
}

@Composable
private fun SkeletonRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(RowSpacing)) {
        ScoutSkeleton(Modifier.size(width = PosterWidth, height = PosterHeight))
        Column(verticalArrangement = Arrangement.spacedBy(LineSpacing)) {
            ScoutSkeleton(Modifier.fillMaxWidth(TITLE_WIDTH).height(TitleHeight))
            ScoutSkeleton(Modifier.fillMaxWidth(SUBTITLE_WIDTH).height(SubtitleHeight))
        }
    }
}

@PreviewLightDark
@Composable
private fun ScoutLoadingPreview() = ScoutTheme(dynamicColor = false) { ScoutLoading() }
