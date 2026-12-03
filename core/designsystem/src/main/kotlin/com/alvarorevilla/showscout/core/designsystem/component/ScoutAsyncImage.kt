package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private val PreviewSize = 96.dp

/** Tags of the fallback icons, so tests can tell "no image yet" from "failed". */
internal object ScoutAsyncImageTestTags {
    const val PLACEHOLDER = "scout_async_image_placeholder"
    const val ERROR = "scout_async_image_error"
}

/**
 * Remote image (posters) loaded with Coil, which shares the app's single OkHttp client. Never an
 * empty box: a poster icon while loading or when there is no [url], a broken-image icon when the
 * download fails, both tinted from the theme on a `surfaceVariant` background.
 *
 * @param contentDescription `null` for decorative images (a row poster next to the show name).
 */
@Composable
fun ScoutAsyncImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    var state by remember(url) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }
    val described = if (contentDescription == null) {
        Modifier
    } else {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    }
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(described),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                onState = { state = it }
            )
        }
        val icon = when {
            url == null -> ScoutIcons.Poster
            state is AsyncImagePainter.State.Success -> null
            state is AsyncImagePainter.State.Error -> ScoutIcons.BrokenImage
            else -> ScoutIcons.Poster
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.testTag(
                    if (icon ==
                        ScoutIcons.BrokenImage
                    ) {
                        ScoutAsyncImageTestTags.ERROR
                    } else {
                        ScoutAsyncImageTestTags.PLACEHOLDER
                    }
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ScoutAsyncImagePreview() = ScoutTheme(dynamicColor = false) {
    ScoutAsyncImage(url = null, contentDescription = null, modifier = Modifier.size(PreviewSize))
}
