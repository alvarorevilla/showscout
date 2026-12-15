package com.alvarorevilla.showscout.feature.shows.presentation.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSkeleton

// Shared by the row and detail skeletons: a skeleton line is as tall as the text it stands for.

/**
 * The height one line of [style] takes on screen, at the current font scale. A function, not a
 * `TextStyle` extension: only the skeletons need it.
 */
@Composable
internal fun lineHeightOf(style: TextStyle): Dp =
    with(LocalDensity.current) { style.lineHeight.toDp() }

/**
 * A gray bar vertically centered in a box as tall as one line of text. [modifier] sets its width: a
 * fixed one for single values, most of the line for paragraph text.
 */
@Composable
internal fun SkeletonLine(lineHeight: Dp, barHeight: Dp, modifier: Modifier = Modifier) =
    Box(modifier.height(lineHeight), contentAlignment = Alignment.CenterStart) {
        ScoutSkeleton(Modifier.fillMaxWidth().height(barHeight))
    }
