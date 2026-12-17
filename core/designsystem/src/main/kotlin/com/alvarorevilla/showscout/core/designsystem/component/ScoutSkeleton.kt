package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val SHIMMER_LABEL = "shimmer"
private const val SHIMMER_DURATION_MS = 1_200

private const val PROGRESS_START = 0f
private const val PROGRESS_END = 1f

/** The highlight starts one band-width before the block and ends one after it. */
private const val TRAVEL = 3f
private const val BAND = 1f
private val PreviewWidth = 240.dp
private val PreviewHeight = 16.dp

/** A shimmering block for skeletons; the animation is read in the draw phase, never recomposing. */
@Composable
fun ScoutSkeleton(modifier: Modifier = Modifier, shape: Shape = ScoutTheme.shapes.extraSmall) {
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
            .clip(shape)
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

/** A [barHeight] bar in a box as tall as one line of [style], at the current font scale. */
@Composable
fun ScoutSkeletonLine(style: TextStyle, barHeight: Dp, modifier: Modifier = Modifier) {
    val lineHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
    Box(modifier.height(lineHeight), contentAlignment = Alignment.CenterStart) {
        ScoutSkeleton(Modifier.fillMaxWidth().height(barHeight))
    }
}

/** A whole skeleton as one TalkBack node: [description], said politely; its blocks stay silent. */
fun Modifier.scoutLoadingAnnouncement(description: String): Modifier = clearAndSetSemantics {
    contentDescription = description
    liveRegion = LiveRegionMode.Polite
}

@PreviewLightDark
@Composable
private fun ScoutSkeletonPreview() = ScoutTheme {
    ScoutSkeleton(Modifier.size(width = PreviewWidth, height = PreviewHeight))
}
