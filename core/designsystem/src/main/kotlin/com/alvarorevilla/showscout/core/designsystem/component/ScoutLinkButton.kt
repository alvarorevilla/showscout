package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TEXT = "Official site"
private const val PREVIEW_URL = "https://www.tvmaze.com/"

/** Material's minimum touch target: the link is easy to hit even when its text is short. */
private val MinTouchSize = 48.dp
private val LinkHorizontalPadding = 12.dp

/** Paddings of a [ScoutLinkButton]. */
public object ScoutLinkButtonDefaults {
    /** Room on both sides, as a text button has: for a link standing on its own (centered). */
    internal val ContentPadding: PaddingValues = PaddingValues(horizontal = LinkHorizontalPadding)

    /**
     * No room before the text, so it starts where the text above it starts (the detail header).
     * The touch target still reaches 48 dp after the text.
     */
    public val StartAlignedContentPadding: PaddingValues =
        PaddingValues(end = LinkHorizontalPadding)
}

/**
 * A link to an external page (TVMaze credit, official site, IMDb). Opening a URL throws when no app
 * on the device can handle it; the link reports that through [onLinkError] (the screen shows a
 * message) instead of crashing. Used by search and detail, so it lives here: one definition of
 * the rule instead of a copy per screen.
 *
 * Read as a link, not a button: Compose has no link role, so its accessibility text carries the URL
 * as a [LinkAnnotation.Url], which Android turns into a URL span that TalkBack announces as a link.
 * Drawn like Material's text button, with a 48 dp touch target over the whole area. *Rejected:*
 * Material's `TextButton`, which always says "button"; a `Text` with the link inside, whose touch
 * area is only the glyphs.
 */
@Composable
public fun ScoutLinkButton(
    text: String,
    url: String,
    onLinkError: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ScoutLinkButtonDefaults.ContentPadding
) {
    val uriHandler = LocalUriHandler.current
    val open = {
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            onLinkError()
        }
    }
    // The link TalkBack offers opens through the same path, so a missing app is reported too; it
    // reads the latest `open`, so a new onLinkError is used without rebuilding the text.
    val currentOpen by rememberUpdatedState(open)
    val spoken = remember(text, url) {
        buildAnnotatedString {
            withLink(
                LinkAnnotation.Url(url, linkInteractionListener = {
                    currentOpen()
                })
            ) { append(text) }
        }
    }
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = MinTouchSize, minHeight = MinTouchSize)
            .clip(ButtonDefaults.textShape)
            .clickable(onClick = open)
            .clearAndSetSemantics { this.text = spoken }
            .padding(contentPadding),
        contentAlignment = Alignment.CenterStart
    ) {
        ScoutText(
            text = text,
            style = ScoutTheme.typography.labelLarge,
            color = ScoutTheme.colors.primary
        )
    }
}

@PreviewLightDark
@Composable
private fun ScoutLinkButtonPreview() = ScoutTheme {
    ScoutLinkButton(text = PREVIEW_TEXT, url = PREVIEW_URL, onLinkError = {})
}
