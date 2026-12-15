package com.alvarorevilla.showscout.image

import android.content.Context
import coil3.imageLoader
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.preloadImages
import com.alvarorevilla.showscout.core.designsystem.component.posterRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * [ImagePreloader] on the app's Coil image loader (the one built on the shared OkHttp client), so
 * the screen then draws the posters from its memory cache.
 */
internal class CoilImagePreloader @Inject constructor(
    @ApplicationContext private val context: Context
) : ImagePreloader {

    override suspend fun preload(urls: List<String>) = preloadImages(urls) { url ->
        // enqueue + await: the download belongs to the image loader, so the 3 s cap or a newer
        // query stop the wait, not the download, and the image still reaches the cache. A failed
        // image completes with an ErrorResult; it never throws.
        context.imageLoader.enqueue(posterRequest(context, url)).job.await()
    }
}
