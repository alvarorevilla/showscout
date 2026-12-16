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
 * references show the screens as on the phone with no network. Each is put in Coil's memory cache
 * under its resource path, the image URL of the test data, so `ScoutAsyncImage` draws it on the
 * first frame; a path not seeded shows the error icon. Each capture installs its own loader with a
 * fixed-size cache. *Rejected:* seeding the shared loader, whose cache is sized from the device
 * and keeps earlier tests' posters, so a full run could evict a list's first posters.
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
