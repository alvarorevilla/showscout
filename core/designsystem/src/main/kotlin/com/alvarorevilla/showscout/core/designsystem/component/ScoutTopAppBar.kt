package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

/** Sample title for the preview only. */
private const val PREVIEW_TITLE = "ShowScout"

/**
 * Top bar of every screen. The title is a heading for TalkBack; the back button (48 dp, labelled)
 * appears only when [onBack] is given, so the start screen cannot show a dead back arrow. [actions]
 * sit at the top right (the search screen's language and theme switches).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoutTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                overflow = TextOverflow.Ellipsis,
                maxLines = 1
            )
        },
        modifier = modifier,
        actions = actions,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        ScoutIcons.Back,
                        contentDescription = stringResource(R.string.scout_cd_back)
                    )
                }
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun ScoutTopAppBarPreview() = ScoutTheme {
    ScoutTopAppBar(title = PREVIEW_TITLE, onBack = {})
}
