package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TEXT = "Girls"

/**
 * Text of the app. Wraps Material's [Text] so features get the theme's content color and text
 * styles (`ScoutTheme.typography`) without importing Material. Sizes are in `sp`: they scale with
 * the user's font size.
 */
@Composable
fun ScoutText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = style
    )
}

@PreviewLightDark
@Composable
private fun ScoutTextPreview() = ScoutTheme(dynamicColor = false) {
    ScoutText(PREVIEW_TEXT, style = ScoutTheme.typography.titleMedium)
}
