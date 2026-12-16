package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_MESSAGE = "No shows found."

/** A successful answer with nothing to show, read by TalkBack once the current speech ends. */
@Composable
fun ScoutEmpty(message: String, modifier: Modifier = Modifier) {
    StateLayout(icon = ScoutIcons.NoResults, modifier = modifier) {
        ScoutText(
            text = message,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = ScoutTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

@PreviewLightDark
@Composable
private fun ScoutEmptyPreview() = ScoutTheme {
    ScoutEmpty(message = PREVIEW_MESSAGE)
}
