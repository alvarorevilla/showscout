package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TEXT = "Show data from TVMaze"

/**
 * Low-emphasis action, for links (the TVMaze credit, external sites). Material's text button keeps
 * a 48 dp touch target, unlike a clickable `Text`.
 */
@Composable
fun ScoutTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier) { Text(text) }
}

@PreviewLightDark
@Composable
private fun ScoutTextButtonPreview() = ScoutTheme(dynamicColor = false) {
    ScoutTextButton(text = PREVIEW_TEXT, onClick = {})
}
