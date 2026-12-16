package com.alvarorevilla.showscout.image

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.alvarorevilla.showscout.ShowScoutApplication
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * The adapter warms the app's own image cache, a failed image does not block it, a huge poster is
 * not decoded at full size, and a small one is not scaled up.
 */
@OptIn(DelicateCoilApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real PNG encoding and decoding
class CoilImagePreloaderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<ShowScoutApplication>()
    private val preloader = CoilImagePreloader(app)

    /** Coil's image loader is a process-wide singleton: each test starts and ends without one. */
    @Before
    fun setUp() = SingletonImageLoader.reset()

    @After
    fun tearDown() = SingletonImageLoader.reset()

    @Test
    fun `GIVEN a huge poster and a missing one WHEN preloaded THEN the first is cached, reduced`() {
        // Given
        val huge = folder.newFile(HUGE_PNG).apply {
            outputStream().use {
                Bitmap.createBitmap(HUGE_PIXELS, HUGE_PIXELS, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.PNG, QUALITY, it)
            }
        }.toURI().toString()
        val missing = folder.root.resolve(MISSING_PNG).toURI().toString()

        // When: returns although one image fails. runBlocking, not runTest: Coil works on its own
        // dispatchers, which virtual time does not wait for.
        runBlocking { preloader.preload(listOf(huge, missing)) }

        // Then
        val cache = assertNotNull(SingletonImageLoader.get(app).memoryCache)
        val cached = assertNotNull(cache.keys.firstOrNull { it.key == huge }?.let { cache[it] })
        assertTrue(cached.image.width < HUGE_PIXELS)
    }

    @Test
    fun `GIVEN a small poster WHEN preloaded THEN cached at its own size`() {
        // Given: the size of a TVMaze medium poster
        val small = folder.newFile(SMALL_PNG).apply {
            outputStream().use {
                Bitmap.createBitmap(SMALL_WIDTH, SMALL_HEIGHT, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.PNG, QUALITY, it)
            }
        }.toURI().toString()

        // When: runBlocking, as above
        runBlocking { preloader.preload(listOf(small)) }

        // Then: not scaled up to the preload's maximum size
        val cache = assertNotNull(SingletonImageLoader.get(app).memoryCache)
        val cached = assertNotNull(cache.keys.firstOrNull { it.key == small }?.let { cache[it] })
        assertEquals(SMALL_WIDTH, cached.image.width)
        assertEquals(SMALL_HEIGHT, cached.image.height)
    }

    private companion object {
        const val SMALL_PNG = "small.png"
        const val SMALL_WIDTH = 210
        const val SMALL_HEIGHT = 295
        const val HUGE_PNG = "huge.png"
        const val MISSING_PNG = "missing.png"
        const val HUGE_PIXELS = 3_000
        const val QUALITY = 100
    }
}
