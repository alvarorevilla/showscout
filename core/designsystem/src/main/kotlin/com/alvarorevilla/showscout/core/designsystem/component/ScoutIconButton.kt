package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_LABEL = "Preview"

/**
 * Icon-only action, such as the top bar's back or the search field's clear (48 dp touch target
 * from Material). [contentDescription] says what the button is and does, since the icon alone
 * does not.
 */
@Composable
internal fun ScoutIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun ScoutIconButtonsPreview() = ScoutTheme {
    Row {
        ScoutIconButton(ScoutIcons.Back, PREVIEW_LABEL, onClick = {})
        ScoutIconButton(ScoutIcons.Clear, PREVIEW_LABEL, onClick = {})
    }
}
