package com.alvarorevilla.showscout.feature.shows.presentation

import com.alvarorevilla.showscout.core.architecture.presentation.loading.ImagePreloader
import com.alvarorevilla.showscout.core.testing.recordingCancellation
import kotlinx.coroutines.delay

/** Records every batch of URLs, and each one canceled, and takes [delayMs] of virtual time. */
class FakeImagePreloader(var delayMs: Long = NO_DELAY) : ImagePreloader {
    val batches: List<List<String>>
        get() = recordedBatches.toList()
    private val recordedBatches = mutableListOf<List<String>>()

    val canceledBatches: List<List<String>>
        get() = recordedCanceledBatches.toList()
    private val recordedCanceledBatches = mutableListOf<List<String>>()

    override suspend fun preload(urls: List<String>) {
        recordedBatches += urls
        recordingCancellation(onCanceled = { recordedCanceledBatches += urls }) {
            delay(delayMs)
        }
    }

    private companion object {
        const val NO_DELAY = 0L
    }
}
