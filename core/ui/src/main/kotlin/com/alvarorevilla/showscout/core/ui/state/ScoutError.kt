package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.component.ScoutButton
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.R
import com.alvarorevilla.showscout.core.ui.error.ErrorUi
import com.alvarorevilla.showscout.core.ui.error.Recovery
import com.alvarorevilla.showscout.core.ui.error.toErrorUi

private val NoteSpacing = 8.dp

/**
 * Error state. The message (with the auto-retry note) is one polite live region, so TalkBack announces it
 * when it appears. The
 * action follows [ErrorUi.recovery]: Back when retrying cannot help (if [onBack] is given; a
 * start screen has nowhere to go and offers Retry), Retry otherwise; a network
 * error also tells the user it will retry by itself when the connection returns.
 */
@Composable
fun ScoutError(
    error: ErrorUi,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val icon = if (error.recovery ==
        Recovery.RetryWhenOnline
    ) {
        ScoutIcons.Offline
    } else {
        ScoutIcons.Error
    }
    StateLayout(icon = icon, modifier = modifier) {
        // One announced node: the message and, for network errors, the auto-retry note.
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {
                liveRegion =
                    LiveRegionMode.Polite
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NoteSpacing)
        ) {
            Text(
                text = stringResource(error.messageRes),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            if (error.recovery == Recovery.RetryWhenOnline) {
                Text(
                    text = stringResource(R.string.error_retry_when_online),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (error.recovery == Recovery.GoBack && onBack != null) {
            ScoutButton(text = stringResource(R.string.action_back), onClick = onBack)
        } else {
            // Retry or retry-when-online; also GoBack on a screen with nowhere to go back.
            ScoutButton(text = stringResource(R.string.action_retry), onClick = onRetry)
        }
    }
}

@PreviewLightDark
@Composable
private fun ScoutErrorPreview() = ScoutTheme(dynamicColor = false) {
    ScoutError(error = DataError.Network.toErrorUi(), onRetry = {}, onBack = {})
}
