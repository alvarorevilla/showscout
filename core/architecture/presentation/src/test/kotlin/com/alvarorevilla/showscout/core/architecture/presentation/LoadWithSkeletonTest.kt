package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The one load of every screen: the skeleton only after the loading delay, images of a success
 * preloaded before it is shown, and the outcome folded into the screen's result, as one flow.
 */
class LoadWithSkeletonTest {

    private val preloader = RecordingPreloader()

    @Test
    fun `GIVEN a success with images WHEN loaded THEN they are preloaded, then its result`() =
        runTest {
            // When
            val results = preloader.loadWithSkeleton(
                request = { Outcome.Success(IMAGES) },
                imagesOf = { it },
                loading = LOADING,
                onSuccess = { SUCCESS },
                onFailure = { FAILURE }
            ).toList()

            // Then
            assertEquals(listOf(SUCCESS), results)
            assertEquals(listOf(IMAGES), preloader.batches)
        }

    @Test
    fun `GIVEN a success without images WHEN loaded THEN no preload call`() = runTest {
        // When
        val results = preloader.loadWithSkeleton(
            request = { Outcome.Success(emptyList<String>()) },
            imagesOf = { it },
            loading = LOADING,
            onSuccess = { SUCCESS },
            onFailure = { FAILURE }
        ).toList()

        // Then
        assertEquals(listOf(SUCCESS), results)
        assertEquals(emptyList(), preloader.batches)
    }

    @Test
    fun `GIVEN a failure WHEN loaded THEN nothing preloaded and the failure result`() = runTest {
        // When
        val results = preloader.loadWithSkeleton(
            request = { Outcome.Failure(DataError.Network) },
            imagesOf = { _: List<String> -> IMAGES },
            loading = LOADING,
            onSuccess = { SUCCESS },
            onFailure = { error -> if (error == DataError.Network) FAILURE else SUCCESS }
        ).toList()

        // Then
        assertEquals(listOf(FAILURE), results)
        assertEquals(emptyList(), preloader.batches)
    }

    @Test
    fun `GIVEN slow images WHEN loading THEN Loading once, after 150 ms, until they are ready`() =
        runTest {
            // Given
            preloader.delayMs = SLOW_MS
            val results = mutableListOf<String>()
            launch {
                preloader.loadWithSkeleton(
                    request = { Outcome.Success(IMAGES) },
                    imagesOf = { it },
                    loading = LOADING,
                    onSuccess = { SUCCESS },
                    onFailure = { FAILURE }
                ).collect { results += it }
            }

            // When
            advanceTimeBy(LOADING_DELAY_MS + 1)
            runCurrent()
            val whilePreloading = results.toList()
            advanceUntilIdle()

            // Then
            assertEquals(listOf(LOADING), whilePreloading)
            assertEquals(listOf(LOADING, SUCCESS), results)
        }

    /** Records each batch and takes [delayMs] of virtual time. */
    private class RecordingPreloader : ImagePreloader {
        val batches = mutableListOf<List<String>>()
        var delayMs = 0L

        override suspend fun preload(urls: List<String>) {
            batches += urls
            delay(delayMs)
        }
    }

    private companion object {
        const val IMAGE = "https://static.tvmaze.com/poster"
        val IMAGES = listOf(IMAGE)
        const val LOADING = "skeleton"
        const val SUCCESS = "shown"
        const val FAILURE = "failed"
        const val SLOW_MS = 1_000L
    }
}
