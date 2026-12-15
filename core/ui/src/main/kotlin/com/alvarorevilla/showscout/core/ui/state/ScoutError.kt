package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.R
import com.alvarorevilla.showscout.core.ui.error.ErrorUi
import com.alvarorevilla.showscout.core.ui.error.Recovery
import com.alvarorevilla.showscout.core.ui.error.toErrorUi

private val NoteSpacing = 8.dp

/**
 * Error state. The message (with the auto-retry note) is one polite live region, so TalkBack
 * announces it when it appears. The action follows [ErrorUi.recovery]: Back when retrying cannot
 * help (if [onBack] is given; a start screen has nowhere to go and offers Retry), Retry otherwise.
 *
 * A network error says it will retry by itself only while [isOffline]: the automatic retry runs on
 * a reconnection, so after a connection that failed while the device reports online none is coming,
 * and the screen shows the message and Retry only. The message is the same in both cases, true in
 * both. *Rejected:* the note on every network error, a promise nothing kept while online; a second
 * message for the online case, which the user could not act on differently.
 */
@Composable
fun ScoutError(
    error: ErrorUi,
    isOffline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val waitsForNetwork = error.recovery == Recovery.RetryWhenOnline
    val retriesByItself = waitsForNetwork && isOffline
    val icon = if (waitsForNetwork) {
        ScoutIcons.Offline
    } else {
        ScoutIcons.Error
    }
    StateLayout(icon = icon, modifier = modifier) {
        // One announced node: the message and, for a network error while offline, the note.
        val announced = Modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        }
        Column(
            modifier = announced,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NoteSpacing)
        ) {
            ScoutText(
                text = stringResource(error.messageRes),
                style = ScoutTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            if (retriesByItself) {
                ScoutText(
                    text = stringResource(R.string.error_retry_when_connection_returns),
                    color = ScoutTheme.colors.onSurfaceVariant,
                    style = ScoutTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        // Exhaustive: a new recovery must decide its button here. GoBack on a screen with nowhere
        // to go back (the start screen) offers Retry instead.
        val back = when (error.recovery) {
            Recovery.GoBack -> onBack
            Recovery.Retry, Recovery.RetryWhenOnline -> null
        }
        if (back != null) {
            ScoutButton(text = stringResource(R.string.action_back), onClick = back)
        } else {
            ScoutButton(text = stringResource(R.string.action_retry), onClick = onRetry)
        }
    }
}

@PreviewLightDark
@Composable
private fun ScoutErrorPreview() = ScoutTheme {
    ScoutError(error = DataError.Network.toErrorUi(), isOffline = true, onRetry = {}, onBack = {})
}
