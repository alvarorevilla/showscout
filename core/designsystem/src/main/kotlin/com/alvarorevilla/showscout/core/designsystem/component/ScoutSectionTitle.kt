package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TITLE = "Top rated"

/** Title of a section of a screen: `titleMedium`, and a heading so TalkBack can jump to it. */
@Composable
fun ScoutSectionTitle(text: String, modifier: Modifier = Modifier) {
    ScoutText(
        text = text,
        modifier = modifier.semantics { heading() },
        style = ScoutTheme.typography.titleMedium
    )
}

@PreviewLightDark
@Composable
private fun ScoutSectionTitlePreview() = ScoutTheme(dynamicColor = false) {
    ScoutSectionTitle(PREVIEW_TITLE)
}
