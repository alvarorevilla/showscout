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

/**
 * Empty state: a successful answer with nothing to show. [message] comes from the screen's strings.
 * It replaces the content without moving focus, so it is a polite live region, as errors are:
 * TalkBack says it once the current speech ends. *Rejected:* assertive, which would cut off what
 * the user is hearing (the typed letter) for a message that is not urgent.
 */
@Composable
public fun ScoutEmpty(message: String, modifier: Modifier = Modifier) {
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
