package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val SHIMMER_LABEL = "shimmer"
private const val SHIMMER_DURATION_MS = 1_200

/** The shimmer's progress runs from 0 to 1 on every pass. */
private const val PROGRESS_START = 0f
private const val PROGRESS_END = 1f

/** The highlight travels from one band-width before the start to one after the end. */
private const val TRAVEL = 3f
private const val BAND = 1f
private val Corner = 4.dp
private val PreviewWidth = 240.dp
private val PreviewHeight = 16.dp

/**
 * Placeholder block with a shimmer, for skeleton layouts that keep the shape of the content (no
 * layout jump when results arrive, unlike a spinner). Built with Compose animation only, no
 * external library. The animated value is read in the draw phase, so it never recomposes.
 */
@Composable
public fun ScoutSkeleton(modifier: Modifier = Modifier) {
    val base = ScoutTheme.colors.surfaceVariant
    val highlight = ScoutTheme.colors.surface
    val progress = rememberInfiniteTransition(SHIMMER_LABEL).animateFloat(
        initialValue = PROGRESS_START,
        targetValue = PROGRESS_END,
        animationSpec = infiniteRepeatable(tween(SHIMMER_DURATION_MS, easing = LinearEasing)),
        label = SHIMMER_LABEL
    )
    Box(
        modifier
            .clip(RoundedCornerShape(Corner))
            .drawBehind {
                val band = size.width * BAND
                val x = (progress.value * TRAVEL - BAND) * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(base, highlight, base),
                        start = Offset(x, 0f),
                        end = Offset(x + band, size.height)
                    )
                )
            }
    )
}

@PreviewLightDark
@Composable
private fun ScoutSkeletonPreview() = ScoutTheme {
    ScoutSkeleton(Modifier.size(width = PreviewWidth, height = PreviewHeight))
}
