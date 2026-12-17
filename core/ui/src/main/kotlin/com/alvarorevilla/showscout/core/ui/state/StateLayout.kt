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

private val IconSize = 48.dp

/** The empty and error states' layout; it scrolls, so the action stays reachable at large fonts. */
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
            .padding(ScoutTheme.spacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(
            ScoutTheme.spacing.large,
            Alignment.CenterVertically
        ),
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
