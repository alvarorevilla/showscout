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

@Composable
internal fun lineHeightOf(style: TextStyle): Dp =
    with(LocalDensity.current) { style.lineHeight.toDp() }

/** A gray bar centered in a box as tall as the line of text it stands for. */
@Composable
internal fun SkeletonLine(lineHeight: Dp, barHeight: Dp, modifier: Modifier = Modifier) =
    Box(modifier.height(lineHeight), contentAlignment = Alignment.CenterStart) {
        ScoutSkeleton(Modifier.fillMaxWidth().height(barHeight))
    }
