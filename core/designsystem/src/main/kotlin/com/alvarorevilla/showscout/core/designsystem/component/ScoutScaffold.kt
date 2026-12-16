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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TITLE = "ShowScout"
private const val PREVIEW_BODY = "Body"

/** The screen frame; [content] pads by the insets it receives, keyboard included. */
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
        // Edge to edge, the keyboard does not shrink the window. See decision "Keyboard insets".
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
        content = content
    )
}

/**
 * The scaffold's padding without the bottom, which a list takes as its `contentPadding`. See
 * decision "Edge-to-edge lists".
 */
@Composable
fun framePadding(scaffoldPadding: PaddingValues): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = scaffoldPadding.calculateStartPadding(direction),
        top = scaffoldPadding.calculateTopPadding(),
        end = scaffoldPadding.calculateEndPadding(direction)
    )
}

@PreviewLightDark
@Composable
private fun ScoutScaffoldPreview() = ScoutTheme {
    ScoutScaffold(topBar = { ScoutTopAppBar(title = PREVIEW_TITLE) }) { ScoutText(PREVIEW_BODY) }
}
