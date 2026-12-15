package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

/**
 * Shared layout of the empty and error states: a decorative icon over centered content. It scrolls
 * when it does not fit (landscape with a large font), so the action under the text stays reachable.
 *
 * @param iconModifier for the icon alone (the error state tags which icon it drew).
 */
@Composable
internal fun StateLayout(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScoutIcon(
            imageVector = icon,
            contentDescription = null,
            modifier = iconModifier.size(IconSize),
            tint = ScoutTheme.colors.onSurfaceVariant
        )
        content()
    }
}
