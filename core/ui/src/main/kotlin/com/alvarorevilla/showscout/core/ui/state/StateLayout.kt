package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutIcon
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private val ScreenPadding = 24.dp
private val Spacing = 16.dp
private val IconSize = 48.dp

/** Shared layout of the empty and error states: a decorative icon over centered content. */
@Composable
internal fun StateLayout(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScoutIcon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(IconSize),
            tint = ScoutTheme.colors.onSurfaceVariant
        )
        content()
    }
}
