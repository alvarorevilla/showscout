package com.alvarorevilla.showscout.feature.shows.presentation

import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import kotlinx.coroutines.delay

/**
 * [ImagePreloader] for this feature's ViewModel tests (its only users, so it lives here): records
 * every batch of URLs and takes [delayMs] of virtual time, so "Loading until the images are
 * ready" is observable without real downloads.
 */
internal class FakeImagePreloader(var delayMs: Long = NO_DELAY) : ImagePreloader {
    /** Each call's URLs, in order. */
    val batches = mutableListOf<List<String>>()

    override suspend fun preload(urls: List<String>) {
        batches += urls
        delay(delayMs)
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}
