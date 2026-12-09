package com.alvarorevilla.showscout.core.designsystem.testing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.memory.MemoryCache

private const val SCHEME = "fake-poster://"
private const val COUNT = 6

// TVMaze's medium poster is 210 × 295; same aspect, so the crop on screen is the real one.
private const val WIDTH = 210
private const val HEIGHT = 295

// Shapes as fractions of the poster: a soft circle up top and a band near the bottom.
private const val CIRCLE_X = 0.62f
private const val CIRCLE_Y = 0.34f
private const val CIRCLE_RADIUS = 0.42f
private const val BAND_TOP = 0.74f
private const val BAND_BOTTOM = 0.8f
private const val SHAPE_ALPHA = 70

/** Top and bottom colour of each poster: distinct, dark enough for both themes. */
private val GRADIENTS = listOf(
    0xFF8C3B2E.toInt() to 0xFF2B1410.toInt(),
    0xFF2E5E8C.toInt() to 0xFF0F1D2B.toInt(),
    0xFF5B7A3A.toInt() to 0xFF1C2612.toInt(),
    0xFF7A4E8C.toInt() to 0xFF241629.toInt(),
    0xFFB7862B.toInt() to 0xFF3A2A0C.toInt(),
    0xFF2E8C7D.toInt() to 0xFF0E2B26.toInt()
)
private const val WHITE = 0xFFFFFFFF.toInt()

/**
 * Posters for the screenshot tests: generated here, never downloaded, so the references show the
 * real layout with an image and need no network, and no artwork with rights enters the repo.
 * Give a row or a detail one of [URLS]; [captureScout] puts every poster in Coil's memory cache
 * before the first frame, where `ScoutAsyncImage` draws it at once, as after a preload in the app.
 */
object ScoutFakePosters {
    val URLS: List<String> = (1..COUNT).map { SCHEME + it }

    internal fun seed(context: Context) {
        val cache = SingletonImageLoader.get(context).memoryCache ?: return
        URLS.forEachIndexed { index, url ->
            cache[MemoryCache.Key(url)] = MemoryCache.Value(poster(index).asImage())
        }
    }

    private fun poster(index: Int): Bitmap {
        val (top, bottom) = GRADIENTS[index % GRADIENTS.size]
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val width = WIDTH.toFloat()
        val height = HEIGHT.toFloat()
        canvas.drawRect(
            0f,
            0f,
            width,
            height,
            Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, height, top, bottom, Shader.TileMode.CLAMP)
            }
        )
        val shape = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WHITE
            alpha = SHAPE_ALPHA
        }
        canvas.drawCircle(width * CIRCLE_X, height * CIRCLE_Y, width * CIRCLE_RADIUS, shape)
        canvas.drawRect(0f, height * BAND_TOP, width, height * BAND_BOTTOM, shape)
        return bitmap
    }
}
