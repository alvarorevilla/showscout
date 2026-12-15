package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The one load of every screen: the skeleton only after the loading delay, images of a success
 * preloaded before it is shown, and the outcome folded into the screen's result.
 */
class LoadWithSkeletonTest {

    private val preloader = RecordingPreloader()
    private var loadings = 0

    @Test
    fun `GIVEN a success with images WHEN loaded THEN they are preloaded, then its result`() =
        runTest {
            // When
            val result = preloader.loadWithSkeleton(
                request = { Outcome.Success(IMAGES) },
                imagesOf = { it },
                onLoading = { loadings++ },
                onSuccess = { SUCCESS },
                onFailure = { FAILURE }
            )

            // Then
            assertEquals(SUCCESS, result)
            assertEquals(listOf(IMAGES), preloader.batches)
            assertEquals(0, loadings)
        }

    @Test
    fun `GIVEN a success without images WHEN loaded THEN no preload call`() = runTest {
        // When
        val result = preloader.loadWithSkeleton(
            request = { Outcome.Success(emptyList<String>()) },
            imagesOf = { it },
            onLoading = { loadings++ },
            onSuccess = { SUCCESS },
            onFailure = { FAILURE }
        )

        // Then
        assertEquals(SUCCESS, result)
        assertEquals(emptyList(), preloader.batches)
    }

    @Test
    fun `GIVEN a failure WHEN loaded THEN nothing preloaded and the failure result`() = runTest {
        // When
        val result = preloader.loadWithSkeleton(
            request = { Outcome.Failure(DataError.Network) },
            imagesOf = { _: List<String> -> IMAGES },
            onLoading = { loadings++ },
            onSuccess = { SUCCESS },
            onFailure = { error -> if (error == DataError.Network) FAILURE else SUCCESS }
        )

        // Then
        assertEquals(FAILURE, result)
        assertEquals(emptyList(), preloader.batches)
    }

    @Test
    fun `GIVEN slow images WHEN loading THEN Loading once, after 150 ms, until they are ready`() =
        runTest {
            // Given
            preloader.delayMs = SLOW_MS
            var result: String? = null
            launch {
                result = preloader.loadWithSkeleton(
                    request = { Outcome.Success(IMAGES) },
                    imagesOf = { it },
                    onLoading = { loadings++ },
                    onSuccess = { SUCCESS },
                    onFailure = { FAILURE }
                )
            }

            // When
            advanceTimeBy(LOADING_DELAY_MS + 1)
            runCurrent()
            val whilePreloading = listOf(loadings, result)
            advanceUntilIdle()

            // Then
            assertEquals(listOf<Any?>(1, null), whilePreloading)
            assertEquals(SUCCESS, result)
            assertEquals(1, loadings)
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
        const val SUCCESS = "shown"
        const val FAILURE = "failed"
        const val SLOW_MS = 1_000L
    }
}
