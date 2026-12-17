package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

/** Renders [content] in `ScoutTheme`, its links opened by [uriHandler] instead of a browser. */
fun ComposeContentTestRule.setScoutContent(
    uriHandler: UriHandler = RecordingUriHandler(),
    content: @Composable () -> Unit
) = setContent {
    CompositionLocalProvider(LocalUriHandler provides uriHandler) { ScoutTheme(content = content) }
}
