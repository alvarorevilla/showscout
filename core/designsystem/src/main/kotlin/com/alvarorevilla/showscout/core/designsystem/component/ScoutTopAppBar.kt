package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_TITLE = "ShowScout"

/** The title is a heading; the back button shows only with [onBack]. */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar and its colors are still experimental
@Composable
fun ScoutTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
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
        // Material animates its own container color, so the bar would lag a light/dark switch.
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent
        ),
        navigationIcon = {
            if (onBack != null) {
                ScoutIconButton(
                    icon = ScoutIcons.Back,
                    contentDescription = stringResource(R.string.scout_back),
                    onClick = onBack
                )
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun ScoutTopAppBarPreview() = ScoutTheme {
    ScoutTopAppBar(title = PREVIEW_TITLE, onBack = {})
}
