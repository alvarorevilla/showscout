package com.alvarorevilla.showscout.feature.shows.presentation

import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.testing.recordingCancellation
import kotlinx.coroutines.delay

/** Records every batch of URLs, and each one canceled, and takes [delayMs] of virtual time. */
class FakeImagePreloader(var delayMs: Long = NO_DELAY) : ImagePreloader {
    val batches: List<List<String>>
        get() = recordedBatches.toList()
    private val recordedBatches = mutableListOf<List<String>>()

    val cancelledBatches: List<List<String>>
        get() = recordedCancelledBatches.toList()
    private val recordedCancelledBatches = mutableListOf<List<String>>()

    override suspend fun preload(urls: List<String>) {
        recordedBatches += urls
        recordingCancellation(onCancelled = { recordedCancelledBatches += urls }) {
            delay(delayMs)
        }
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}
