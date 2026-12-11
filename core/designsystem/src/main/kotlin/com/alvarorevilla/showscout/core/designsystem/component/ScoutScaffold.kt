package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TITLE = "ShowScout"
private const val PREVIEW_BODY = "Body"

/**
 * Transient messages of a screen (one-off effects such as "No app can open this link"). Wraps
 * Material's host so features never touch Material types.
 */
@Stable
class ScoutSnackbarState internal constructor(internal val host: SnackbarHostState) {
    /** Shows [message] and suspends until it is dismissed or replaced. */
    suspend fun show(message: String) {
        host.showSnackbar(message)
    }
}

/** A [ScoutSnackbarState] that survives recomposition. */
@Composable
fun rememberScoutSnackbarState(): ScoutSnackbarState = remember {
    ScoutSnackbarState(SnackbarHostState())
}

/**
 * Screen frame: top bar, snackbar host and content. [content] receives the insets (system bars,
 * top bar and keyboard) it must pad by, since the app draws edge to edge. Scrolling content pads by
 * [withoutBottom] and takes the bottom as its own content padding (edge-to-edge lists).
 */
@Composable
fun ScoutScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    snackbarState: ScoutSnackbarState? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        snackbarHost = { snackbarState?.let { SnackbarHost(it.host) } },
        // The app draws edge to edge, so the keyboard does not shrink the window: without the IME
        // inset, centered content (an error's Retry button) would sit behind the keyboard.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
        content = content
    )
}

/**
 * The scaffold's padding without the bottom, for edge-to-edge lists: the screen pads by this, and
 * the bottom (`calculateBottomPadding()`: navigation bar or keyboard) becomes the scrolling
 * content's `contentPadding`, so it scrolls under the navigation bar and its last item still clears
 * it. Content that does not scroll pads by the bottom too, or it would sit behind the bar.
 */
@Composable
fun PaddingValues.withoutBottom(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction)
    )
}

@PreviewLightDark
@Composable
private fun ScoutScaffoldPreview() = ScoutTheme {
    ScoutScaffold(topBar = { ScoutTopAppBar(title = PREVIEW_TITLE) }) { ScoutText(PREVIEW_BODY) }
}
