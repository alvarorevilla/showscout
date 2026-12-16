package com.alvarorevilla.showscout.feature.shows.presentation

import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import kotlinx.coroutines.delay

/** Records every batch of URLs and takes [delayMs] of virtual time per batch. */
class FakeImagePreloader(var delayMs: Long = NO_DELAY) : ImagePreloader {
    val batches: List<List<String>>
        get() = recordedBatches.toList()
    private val recordedBatches = mutableListOf<List<String>>()

    override suspend fun preload(urls: List<String>) {
        recordedBatches += urls
        delay(delayMs)
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}
