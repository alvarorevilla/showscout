package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

/**
 * An icon from [ScoutIcons]. [contentDescription] is `null` for decorative icons (next to a text
 * that already says the same); the tint defaults to the surrounding content color.
 */
@Composable
fun ScoutIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

@PreviewLightDark
@Composable
private fun ScoutIconPreview() = ScoutTheme(dynamicColor = false) {
    ScoutIcon(ScoutIcons.Star, contentDescription = null, tint = ScoutTheme.colors.primary)
}
