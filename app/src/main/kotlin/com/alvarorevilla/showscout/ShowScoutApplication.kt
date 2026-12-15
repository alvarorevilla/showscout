package com.alvarorevilla.showscout

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import okhttp3.OkHttpClient

/**
 * Root of the Hilt graph. Also gives Coil its image loader, built on the app's single
 * [OkHttpClient] (one connection pool and one configuration for API calls and posters).
 */
@HiltAndroidApp
internal class ShowScoutApplication :
    Application(),
    SingletonImageLoader.Factory {

    /** Lazy: the client is created on the first image request, not at app start. */
    @Inject
    internal lateinit var okHttpClient: Lazy<OkHttpClient>

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient.get() })) }
            .build()
}
