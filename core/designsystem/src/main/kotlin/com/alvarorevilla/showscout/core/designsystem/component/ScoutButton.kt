package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

/** Sample label for the preview only; screens pass text from `strings.xml`. */
private const val PREVIEW_TEXT = "Retry"

/**
 * Primary action button of the app (Retry, Back). Wraps Material 3 [Button] so every screen shares
 * the same shape and colors. Features use this instead of [Button]. The 48 dp accessibility
 * target comes from Material itself (40 dp drawn, touch area extended to 48 dp) and is asserted
 * by `ScoutButtonTest`; forcing a 48 dp height would only make the button taller than the spec.
 */
@Composable
fun ScoutButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        // The bright amber with dark text in both themes; light `primary` is a darker amber for text.
        colors = ButtonDefaults.buttonColors(
            containerColor = ScoutTheme.colors.primaryContainer,
            contentColor = ScoutTheme.colors.onPrimaryContainer
        )
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@PreviewLightDark
@Composable
private fun ScoutButtonPreview() = ScoutTheme {
    ScoutButton(text = PREVIEW_TEXT, onClick = {})
}
