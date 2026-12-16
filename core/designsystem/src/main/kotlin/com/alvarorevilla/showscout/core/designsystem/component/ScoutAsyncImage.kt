package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.imageLoader
import coil3.memory.MemoryCache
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
fun ScoutAsyncImage(url: String?, contentDescription: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val request = remember(url, context) { url?.let { posterRequest(context, it) } }
    val painter = rememberAsyncImagePainter(model = request)
    val state by painter.state.collectAsStateWithLifecycle()
    val inMemory = rememberInMemory(url)
    Box(
        modifier = modifier
            .background(ScoutTheme.colors.surfaceVariant)
            .then(imageSemantics(contentDescription)),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
        }
        placeholderFor(url, inMemory, state)?.let { placeholder ->
            ScoutIcon(
                imageVector = placeholder.icon,
                contentDescription = null,
                modifier = Modifier.testTag(placeholder.testTag),
                tint = ScoutTheme.colors.onSurfaceVariant
            )
        }
    }
}

/**
 * Whether [url]'s image is already in Coil's memory cache (preloaded before the screen showed): it
 * needs no placeholder, and the painter only reports Success a frame later, which would flash the
 * icon over the poster.
 */
@Composable
private fun rememberInMemory(url: String?): Boolean {
    val context = LocalContext.current
    return remember(url, context) {
        url != null && context.imageLoader.memoryCache?.get(MemoryCache.Key(url)) != null
    }
}

/** An image for TalkBack when it has a [contentDescription]; nothing when it is decorative. */
private fun imageSemantics(contentDescription: String?): Modifier =
    if (contentDescription == null) {
        Modifier
    } else {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    }

/**
 * The icon drawn over the image box, with its test tag: chosen together, so they never disagree.
 */
internal enum class ImagePlaceholder(val testTag: String) {
    /** No image yet, or none to load. */
    Poster(ScoutAsyncImageTestTags.PLACEHOLDER),

    /** The download failed. */
    Broken(ScoutAsyncImageTestTags.ERROR);

    /** Its icon (read from resources, so only in composition). */
    val icon: ImageVector
        @Composable get() = when (this) {
            Poster -> ScoutIcons.Poster
            Broken -> ScoutIcons.BrokenImage
        }
}

/**
 * Which placeholder to draw: the poster icon without a [url] or while loading, none once the image
 * is there ([inMemory], or the painter's [state] is Success), the broken-image icon on Error. Pure,
 * so every case is tested without loading an image.
 */
internal fun placeholderFor(
    url: String?,
    inMemory: Boolean,
    state: AsyncImagePainter.State
): ImagePlaceholder? = when {
    url == null -> ImagePlaceholder.Poster
    inMemory -> null
    state is AsyncImagePainter.State.Success -> null
    state is AsyncImagePainter.State.Error -> ImagePlaceholder.Broken
    else -> ImagePlaceholder.Poster
}

@PreviewLightDark
@Composable
private fun ScoutAsyncImagePreview() = ScoutTheme {
    ScoutAsyncImage(url = null, contentDescription = null, modifier = Modifier.size(PreviewSize))
}
