package com.alvarorevilla.showscout.core.architecture.presentation

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

/** Longest wait for images before a screen is shown anyway, so a slow image never blocks it. */
private const val IMAGE_WAIT_MS = 3_000L

/**
 * Loads images into the app's cache before a screen shows them, so the skeleton gives way to a
 * complete screen instead of posters popping in. Implemented in `:app` with Coil.
 */
public interface ImagePreloader {
    /** Returns when every image is loaded or failed, or after 3 s (`IMAGE_WAIT_MS`). */
    public suspend fun preload(urls: List<String>)
}

/**
 * Runs [load] for each distinct URL in parallel and returns when all are done or after
 * [IMAGE_WAIT_MS]. [load] reports a failed image by returning, not by throwing: a broken poster
 * must not block or fail the screen.
 */
public suspend fun preloadImages(urls: List<String>, load: suspend (String) -> Unit) {
    if (urls.isEmpty()) return
    withTimeoutOrNull(IMAGE_WAIT_MS) {
        coroutineScope { urls.distinct().map { url -> async { load(url) } }.awaitAll() }
    }
}
