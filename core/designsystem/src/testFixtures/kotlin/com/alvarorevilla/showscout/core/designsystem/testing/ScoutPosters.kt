package com.alvarorevilla.showscout.core.designsystem.testing

import android.content.Context
import android.graphics.BitmapFactory
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.memory.MemoryCache

private const val MISSING_POSTER = "Poster not found in the test resources: "

/** Room for every poster of one capture (eight small posters take about 2 MB). */
private const val POSTER_CACHE_BYTES = 64L * 1024 * 1024

/**
 * Real posters for the screenshot tests, read from the test resources, never downloaded: the
 * references show the screens as on the phone and the tests need no network. Each poster is put in
 * Coil's memory cache under its resource path, which the test data uses as the image URL;
 * `ScoutAsyncImage` then draws it on the first frame, as after a preload in the app. A path that is
 * not seeded shows the error icon, so a missing poster is visible in the reference.
 *
 * Every capture installs its own image loader with a memory cache of a fixed size, so a capture
 * never depends on the tests that ran before it in the same JVM. *Rejected:* seeding the shared
 * loader built on first use: its cache is sized from the device's memory and keeps what earlier
 * tests put in it, so under a full run it could evict the first posters of a list before the
 * capture.
 */
internal object ScoutPosters {

    @OptIn(DelicateCoilApi::class)
    fun seed(context: Context, paths: List<String>) {
        val cache = MemoryCache.Builder().maxSizeBytes(POSTER_CACHE_BYTES).build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).memoryCache { cache }.build())
        val loader = checkNotNull(Thread.currentThread().contextClassLoader)
        paths.forEach { path ->
            val bitmap = loader.getResourceAsStream(path)?.use(BitmapFactory::decodeStream)
            cache[MemoryCache.Key(path)] = MemoryCache.Value(
                checkNotNull(bitmap) { MISSING_POSTER + path }.asImage()
            )
        }
    }
}
