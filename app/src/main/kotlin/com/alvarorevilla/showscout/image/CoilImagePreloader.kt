package com.alvarorevilla.showscout.image

import android.content.Context
import coil3.imageLoader
import com.alvarorevilla.showscout.core.architecture.presentation.loading.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.loading.preloadImages
import com.alvarorevilla.showscout.core.designsystem.component.posterRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Preloads into Coil's memory cache, which the screen then draws from. */
internal class CoilImagePreloader @Inject constructor(
    @ApplicationContext private val context: Context
) : ImagePreloader {

    override suspend fun preload(urls: List<String>) = preloadImages(urls) { url ->
        // enqueue + await: the 3 s cap or a newer query stop the wait, not the download.
        context.imageLoader.enqueue(posterRequest(context, url)).job.await()
    }
}
