package com.alvarorevilla.showscout.core.architecture.presentation.loading

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/** A slow image never holds a screen longer than this. */
private const val IMAGE_WAIT_MS = 3_000L

/** Puts a screen's images in the cache before it shows, so no poster pops in. Coil in `:app`. */
interface ImagePreloader {
    /** Returns when every image is loaded or failed, or after [IMAGE_WAIT_MS]. */
    suspend fun preload(urls: List<String>)
}

/**
 * [load] each distinct URL in parallel, for at most [IMAGE_WAIT_MS]. [load] must return, not
 * throw, on a failed image.
 */
suspend fun preloadImages(urls: List<String>, load: suspend (String) -> Unit) {
    if (urls.isEmpty()) return
    withTimeoutOrNull(IMAGE_WAIT_MS) {
        coroutineScope { urls.distinct().map { url -> async { load(url) } }.awaitAll() }
    }
}
