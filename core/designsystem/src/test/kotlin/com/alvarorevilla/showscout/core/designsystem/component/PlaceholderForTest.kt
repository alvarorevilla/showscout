package com.alvarorevilla.showscout.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.asImage
import coil3.compose.AsyncImagePainter
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** The placeholder of every image state, chosen without loading an image. */
@RunWith(AndroidJUnit4::class)
class PlaceholderForTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val request = ImageRequest.Builder(context).data(URL).build()

    @Test
    fun `GIVEN no url WHEN chosen THEN the poster icon`() {
        // Then
        assertEquals(
            ImagePlaceholder.Poster,
            placeholderFor(url = null, inMemory = false, state = AsyncImagePainter.State.Empty)
        )
    }

    @Test
    fun `GIVEN an image loading WHEN chosen THEN the poster icon`() {
        // Then
        assertEquals(
            ImagePlaceholder.Poster,
            placeholderFor(URL, inMemory = false, state = AsyncImagePainter.State.Loading(null))
        )
    }

    @Test
    fun `GIVEN an image already in memory WHEN chosen THEN none, even before Success`() {
        // Then
        assertNull(placeholderFor(URL, inMemory = true, state = AsyncImagePainter.State.Empty))
    }

    @Test
    fun `GIVEN a loaded image WHEN chosen THEN none`() {
        // Given
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val loaded = AsyncImagePainter.State.Success(
            ColorPainter(Color.Black),
            SuccessResult(bitmap.asImage(), request)
        )

        // Then
        assertNull(placeholderFor(URL, inMemory = false, state = loaded))
    }

    @Test
    fun `GIVEN a failed image WHEN chosen THEN the broken-image icon`() {
        // Given
        val failed = AsyncImagePainter.State.Error(
            null,
            ErrorResult(null, request, IllegalStateException(FAILURE))
        )

        // Then
        assertEquals(
            ImagePlaceholder.Broken,
            placeholderFor(URL, inMemory = false, state = failed)
        )
    }

    private companion object {
        const val URL = "https://static.tvmaze.com/poster.jpg"
        const val FAILURE = "not found"
    }
}
