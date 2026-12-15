package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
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
 * Lines of even length for the short centered texts, so no word is left alone on the last line
 * ("connection.", "back."). *Rejected:* the default greedy breaking, which fills each line and
 * leaves a widow; narrower text, which would only move the break for one width and font scale.
 */
private val BalancedLines = LineBreak.Paragraph.copy(strategy = LineBreak.Strategy.Balanced)

/** Test tags of the error state's icon, one per icon. */
internal object ScoutErrorTestTags {
    const val OFFLINE_ICON = "scout_error_offline_icon"
    const val ERROR_ICON = "scout_error_icon"
}

/**
 * Error state. The message (with the auto-retry note) is one polite live region, so TalkBack
 * announces it when it appears. The action follows [ErrorUi.recovery]: Back when retrying cannot
 * help (if [onBack] is given; a start screen has nowhere to go and offers Retry), Retry otherwise.
 *
 * A network error says it will retry by itself only while [isOffline]: the automatic retry runs on
 * a reconnection, so after a connection that failed while the device reports online none is coming,
 * and the screen shows the message and Retry only. The message is the same in both cases, true in
 * both. The offline icon follows the same condition: while online it would say the device is
 * offline, so the generic error icon shows. *Rejected:* the note on every network error, a promise
 * nothing kept while online; a second message for the online case, which the user could not act on
 * differently; the offline icon for every network error, untrue while online.
 */
@Composable
public fun ScoutError(
    error: ErrorUi,
    isOffline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val retriesByItself = error.recovery == Recovery.RetryWhenOnline && isOffline
    val icon = if (retriesByItself) ErrorIcon.Offline else ErrorIcon.Generic
    StateLayout(
        icon = icon.vector,
        modifier = modifier,
        iconModifier = Modifier.testTag(icon.testTag)
    ) {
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
                style = ScoutTheme.typography.bodyLarge.copy(lineBreak = BalancedLines),
                textAlign = TextAlign.Center
            )
            if (retriesByItself) {
                ScoutText(
                    text = stringResource(R.string.error_retry_when_connection_returns),
                    color = ScoutTheme.colors.onSurfaceVariant,
                    style = ScoutTheme.typography.bodyMedium.copy(lineBreak = BalancedLines),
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

/**
 * The icon drawn over the error, with its test tag: chosen together, so they never disagree.
 */
private enum class ErrorIcon(val testTag: String) {
    /** A network error while the device is offline. */
    Offline(ScoutErrorTestTags.OFFLINE_ICON),

    /** Any other case. */
    Generic(ScoutErrorTestTags.ERROR_ICON);

    /** Its image (read from resources, so only in composition). */
    val vector: ImageVector
        @Composable get() = when (this) {
            Offline -> ScoutIcons.Offline
            Generic -> ScoutIcons.Error
        }
}

@PreviewLightDark
@Composable
private fun ScoutErrorPreview() = ScoutTheme {
    ScoutError(error = DataError.Network.toErrorUi(), isOffline = true, onRetry = {}, onBack = {})
}
