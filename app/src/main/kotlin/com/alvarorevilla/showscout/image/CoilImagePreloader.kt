package com.alvarorevilla.showscout.image

import android.content.Context
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.size.Precision
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.preloadImages
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Longest side a poster is decoded to: more than the detail draws (~600 px), far less than an
 * original TVMaze poster (up to 4096 px), so the cache holds a usable size, not a huge bitmap. A
 * maximum, not a target: with inexact precision a smaller poster keeps its own size. *Rejected:*
 * Coil's default exact precision, which would scale a 210×295 poster up to about 729×1024.
 */
private const val MAX_POSTER_PX = 1_024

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
        context.imageLoader.enqueue(
            ImageRequest.Builder(context)
                .data(url)
                .size(MAX_POSTER_PX)
                .precision(Precision.INEXACT)
                .build()
        ).job.await()
    }
}
