package com.alvarorevilla.showscout.core.testing

import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import kotlinx.coroutines.delay

/**
 * [ImagePreloader] for ViewModel tests: records every batch of URLs and takes [delayMs] of virtual
 * time, so "Loading until the images are ready" is observable without real downloads.
 */
class FakeImagePreloader(var delayMs: Long = NO_DELAY) : ImagePreloader {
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
