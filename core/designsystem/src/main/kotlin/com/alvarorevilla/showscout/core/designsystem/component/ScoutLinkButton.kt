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

private val MinTouchSize = 48.dp
private val LinkHorizontalPadding = 12.dp

private val ContentPadding: PaddingValues = PaddingValues(horizontal = LinkHorizontalPadding)

object ScoutLinkButtonDefaults {
    /** Starts where the text above starts; the touch target still reaches 48 dp. */
    val StartAlignedContentPadding: PaddingValues =
        PaddingValues(end = LinkHorizontalPadding)
}

/**
 * A link TalkBack reads as a link; [onLinkError] reports a URL no app can open instead of crashing.
 * See decision "Link role".
 */
@Composable
fun ScoutLinkButton(
    text: String,
    url: String,
    onLinkError: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ContentPadding
) {
    val uriHandler = LocalUriHandler.current
    val open = {
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            onLinkError()
        }
    }
    // TalkBack's link opens through the same path, so a missing app is reported there too.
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
