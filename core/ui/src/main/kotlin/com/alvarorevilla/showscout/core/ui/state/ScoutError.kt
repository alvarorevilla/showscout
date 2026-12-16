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

/** Lines of even length, so no word is left alone on the last line of a centered text. */
private val BalancedLines = LineBreak.Paragraph.copy(strategy = LineBreak.Strategy.Balanced)

internal object ScoutErrorTestTags {
    const val OFFLINE_ICON = "scout_error_offline_icon"
    const val ERROR_ICON = "scout_error_icon"
}

/**
 * Error state, announced once by TalkBack. The automatic-retry note and offline icon show only
 * while [isOffline]; without [onBack], Back becomes Retry. See decision "Automatic-retry note".
 */
@Composable
fun ScoutError(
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
        // Exhaustive, so a new recovery must decide its button here.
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

/** The icon and its test tag, chosen together so they never disagree. */
private enum class ErrorIcon(val testTag: String) {
    Offline(ScoutErrorTestTags.OFFLINE_ICON),

    Generic(ScoutErrorTestTags.ERROR_ICON);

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
