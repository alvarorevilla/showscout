package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_MESSAGE = "No shows found"

/** Empty state: a successful answer with nothing to show. [message] comes from the screen's strings. */
@Composable
fun ScoutEmpty(message: String, modifier: Modifier = Modifier) {
    StateLayout(icon = ScoutIcons.NoResults, modifier = modifier) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

@PreviewLightDark
@Composable
private fun ScoutEmptyPreview() = ScoutTheme(dynamicColor = false) {
    ScoutEmpty(message = PREVIEW_MESSAGE)
}
