package com.alvarorevilla.showscout.core.designsystem.component

import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Scale

/**
 * Longest side a poster is decoded to: more than the detail draws (~600 px), far less than an
 * original TVMaze poster (often 2000×3000), so the cache holds a usable size, not a huge bitmap. A
 * maximum, not a target: with inexact precision a smaller poster keeps its own size. *Rejected:*
 * Coil's default exact precision, which would scale a 210×295 poster up to about 729×1024.
 */
private const val MAX_POSTER_PX = 1_024

/**
 * The one request for a poster, used by the preload and by [ScoutAsyncImage]: the same size,
 * precision and scale, so the poster drawn is the one preloaded, served from memory. *Rejected:* a
 * request per caller: Coil serves a cached image only to a request it satisfies, and the painter's
 * default (the original size) misses every reduced poster and decodes it again at full size.
 */
fun posterRequest(context: PlatformContext, url: String): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .size(MAX_POSTER_PX)
        .precision(Precision.INEXACT)
        .scale(Scale.FIT)
        .build()
