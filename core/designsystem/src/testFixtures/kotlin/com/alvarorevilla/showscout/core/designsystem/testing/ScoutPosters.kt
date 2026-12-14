package com.alvarorevilla.showscout.core.designsystem.testing

import android.content.Context
import android.graphics.BitmapFactory
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.memory.MemoryCache

private const val MISSING_POSTER = "Poster not found in the test resources: "

/**
 * Real posters for the screenshot tests, read from the test resources, never downloaded: the
 * references show the screens as on the phone and the tests need no network. Each poster is put in
 * Coil's memory cache under its resource path, which the test data uses as the image URL;
 * `ScoutAsyncImage` then draws it on the first frame, as after a preload in the app. A path that is
 * not seeded shows the error icon, so a missing poster is visible in the reference.
 */
internal object ScoutPosters {

    fun seed(context: Context, paths: List<String>) {
        val cache = SingletonImageLoader.get(context).memoryCache ?: return
        val loader = checkNotNull(Thread.currentThread().contextClassLoader)
        paths.forEach { path ->
            val bitmap = loader.getResourceAsStream(path)?.use(BitmapFactory::decodeStream)
            cache[MemoryCache.Key(path)] = MemoryCache.Value(
                checkNotNull(bitmap) { MISSING_POSTER + path }.asImage()
            )
        }
    }
}
