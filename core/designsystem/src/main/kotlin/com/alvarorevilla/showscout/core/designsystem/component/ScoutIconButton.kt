package com.alvarorevilla.showscout.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private val FlagWidth = 24.dp
private val FlagHeight = 16.dp
private val FlagCorner = 2.dp
private const val PREVIEW_LABEL = "Preview"

/** Flags the app shows; each one is a full-color vector (never tinted). */
enum class ScoutFlag(@param:DrawableRes internal val drawable: Int) {
    Spain(R.drawable.scout_flag_es),
    UnitedKingdom(R.drawable.scout_flag_gb)
}

/**
 * Icon action of a top bar (48 dp touch target from Material). [contentDescription] says what the
 * button is and does, since the icon alone does not.
 */
@Composable
fun ScoutIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

/** A flag as an icon action, with rounded corners and its own colors. */
@Composable
fun ScoutFlagButton(
    flag: ScoutFlag,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Image(
            painter = painterResource(flag.drawable),
            contentDescription = contentDescription,
            modifier = Modifier.size(FlagWidth, FlagHeight).clip(RoundedCornerShape(FlagCorner))
        )
    }
}

@PreviewLightDark
@Composable
private fun ScoutIconButtonsPreview() = ScoutTheme {
    Row {
        ScoutFlagButton(ScoutFlag.Spain, PREVIEW_LABEL, onClick = {})
        ScoutFlagButton(ScoutFlag.UnitedKingdom, PREVIEW_LABEL, onClick = {})
        ScoutIconButton(ScoutIcons.LightMode, PREVIEW_LABEL, onClick = {})
        ScoutIconButton(ScoutIcons.DarkMode, PREVIEW_LABEL, onClick = {})
    }
}
