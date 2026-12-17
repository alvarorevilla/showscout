package com.alvarorevilla.showscout.core.architecture.presentation.loading

import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Images load in parallel, once each, and the wait never passes 3 s. */
class PreloadImagesTest {

    private val loaded = mutableListOf<String>()

    @Test
    fun `GIVEN two slow images WHEN preloading THEN in parallel`() = runTest {
        // When
        preloadImages(listOf(FIRST, SECOND)) { url ->
            delay(ONE_SECOND_MS)
            loaded += url
        }

        // Then
        assertEquals(ONE_SECOND_MS, currentTime)
        assertEquals(setOf(FIRST, SECOND), loaded.toSet())
    }

    @Test
    fun `GIVEN a repeated URL WHEN preloading THEN loaded once`() = runTest {
        // When
        preloadImages(listOf(FIRST, FIRST, SECOND)) { url -> loaded += url }

        // Then
        assertEquals(listOf(FIRST, SECOND), loaded)
    }

    @Test
    fun `GIVEN an image slower than the cap WHEN preloading THEN it returns at 3 s`() = runTest {
        // When
        preloadImages(listOf(FIRST)) { delay(TEN_SECONDS_MS) }

        // Then
        assertEquals(EXPECTED_CAP_MS, currentTime)
    }

    @Test
    fun `GIVEN no URLs WHEN preloading THEN it returns at once`() = runTest {
        // When
        preloadImages(emptyList()) { url -> loaded += url }

        // Then
        assertEquals(0L, currentTime)
    }

    @Test
    fun `GIVEN no URLs WHEN preloading THEN nothing is loaded`() = runTest {
        // When
        preloadImages(emptyList()) { url -> loaded += url }

        // Then
        assertEquals(emptyList(), loaded)
    }

    private companion object {
        const val FIRST = "https://static.tvmaze.com/1.jpg"
        const val SECOND = "https://static.tvmaze.com/2.jpg"
        const val ONE_SECOND_MS = 1_000L
        const val TEN_SECONDS_MS = 10_000L
        const val EXPECTED_CAP_MS = 3_000L
    }
}
