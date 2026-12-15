package com.alvarorevilla.showscout.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.EventListener
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.decode.DataSource
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * Never an empty box: placeholder without a URL, error icon when it fails, nothing over a loaded
 * image.
 */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real PNG encoding and decoding
class ScoutAsyncImageTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    /** Coil's image loader is a process-wide singleton: each test starts and ends without one. */
    @Before
    fun setUp() = SingletonImageLoader.reset()

    @After
    fun tearDown() = SingletonImageLoader.reset()

    private fun render(url: String?) = composeRule.setContent {
        ScoutTheme {
            ScoutAsyncImage(url = url, contentDescription = null, modifier = Modifier.size(SIZE))
        }
    }

    @Test
    fun `GIVEN no url WHEN rendered THEN the placeholder icon`() {
        // When
        render(url = null)

        // Then
        composeRule.onNodeWithTag(ScoutAsyncImageTestTags.PLACEHOLDER).assertExists()
    }

    @Test
    fun `GIVEN an image that cannot load WHEN rendered THEN the error icon`() {
        // When
        render(url = File(folder.root, MISSING).toURI().toString())

        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(ScoutAsyncImageTestTags.ERROR), TIMEOUT_MS)
    }

    @Test
    fun `GIVEN an image that loads WHEN rendered THEN no fallback icon over it`() {
        // Given
        val image = pngFile(PIXELS, PIXELS)

        // When
        render(url = image)

        // Then
        composeRule.waitUntilDoesNotExist(
            hasTestTag(ScoutAsyncImageTestTags.PLACEHOLDER),
            TIMEOUT_MS
        )
        composeRule.onNodeWithTag(ScoutAsyncImageTestTags.ERROR).assertDoesNotExist()
    }

    @Test
    fun `GIVEN an image in memory WHEN first drawn THEN no placeholder, not even for a frame`() {
        // Given: the image is in Coil's memory cache, as after a preload
        val image = pngFile(PIXELS, PIXELS)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val loaded = runBlocking {
            val request = ImageRequest.Builder(context).data(image).build()
            SingletonImageLoader.get(context).execute(request)
        }
        assertIs<SuccessResult>(loaded)

        // When: only the first frame, no time passes
        composeRule.mainClock.autoAdvance = false
        render(url = image)

        // Then
        composeRule.onNodeWithTag(ScoutAsyncImageTestTags.PLACEHOLDER).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a large preloaded poster WHEN drawn THEN it comes from the memory cache`() {
        // Given: a poster larger than the preload size, preloaded as the app does
        val image = pngFile(LARGE_WIDTH, LARGE_HEIGHT)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sources = CopyOnWriteArrayList<DataSource>()
        val loader = ImageLoader.Builder(context)
            .eventListener(
                object : EventListener() {
                    override fun onSuccess(request: ImageRequest, result: SuccessResult) {
                        sources += result.dataSource
                    }
                }
            )
            .build()
        SingletonImageLoader.setUnsafe(loader)
        val preload = ImageRequest.Builder(context)
            .data(image)
            .size(PRELOAD_PX)
            .precision(Precision.INEXACT)
            .build()
        assertIs<SuccessResult>(runBlocking { loader.execute(preload) })

        // When
        render(url = image)
        composeRule.waitUntil(TIMEOUT_MS) { sources.size == LOADS }

        // Then
        assertEquals(DataSource.MEMORY_CACHE, sources.last())
    }

    private fun pngFile(width: Int, height: Int): String {
        val image = folder.newFile(PNG)
        image.outputStream().use {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.PNG, QUALITY, it)
        }
        return image.toURI().toString()
    }

    private companion object {
        const val MISSING = "missing.png"
        const val PNG = "poster.png"
        const val PIXELS = 4
        const val LARGE_WIDTH = 1_200
        const val LARGE_HEIGHT = 1_800
        const val PRELOAD_PX = 1_024
        const val LOADS = 2
        const val QUALITY = 100
        const val TIMEOUT_MS = 5_000L
        val SIZE = 96.dp
    }
}
