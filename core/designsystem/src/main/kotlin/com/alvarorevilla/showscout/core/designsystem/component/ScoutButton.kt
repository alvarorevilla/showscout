package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TEXT = "Retry"

/** The app's primary action (Retry, Back); Material extends its touch target to 48 dp. */
@Composable
fun ScoutButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        // Bright amber in both themes: light `primary` is a darker amber, for text.
        colors = ButtonDefaults.buttonColors(
            containerColor = ScoutTheme.colors.primaryContainer,
            contentColor = ScoutTheme.colors.onPrimaryContainer
        )
    ) {
        ScoutText(text = text, style = ScoutTheme.typography.labelLarge)
    }
}

@PreviewLightDark
@Composable
private fun ScoutButtonPreview() = ScoutTheme {
    ScoutButton(text = PREVIEW_TEXT, onClick = {})
}
