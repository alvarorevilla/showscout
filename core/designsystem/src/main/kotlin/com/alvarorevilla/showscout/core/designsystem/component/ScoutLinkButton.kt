package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TEXT = "Official site"
private const val PREVIEW_URL = "https://www.tvmaze.com/"

/**
 * A link to an external page (TVMaze credit, official site, IMDb). Opening a URL throws when no app
 * on the device can handle it; the link reports that through [onLinkError] (the screen shows a
 * message) instead of crashing. Used by search and detail, so it lives here: one definition of
 * the rule instead of a copy per screen.
 */
@Composable
fun ScoutLinkButton(
    text: String,
    url: String,
    onLinkError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    ScoutTextButton(
        text = text,
        onClick = {
            try {
                uriHandler.openUri(url)
            } catch (_: IllegalArgumentException) {
                onLinkError()
            }
        },
        modifier = modifier
    )
}

@PreviewLightDark
@Composable
private fun ScoutLinkButtonPreview() = ScoutTheme {
    ScoutLinkButton(text = PREVIEW_TEXT, url = PREVIEW_URL, onLinkError = {})
}
