package com.alvarorevilla.showscout.core.designsystem.component

import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Scale

/** More than the detail draws (~600 px); a maximum, so a smaller poster keeps its own size. */
private const val MAX_POSTER_PX = 1_024

/**
 * The one poster request, for the preload and [ScoutAsyncImage], so the poster drawn is the one
 * preloaded. See decision "Poster preload size".
 */
fun posterRequest(context: PlatformContext, url: String): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .size(MAX_POSTER_PX)
        .precision(Precision.INEXACT)
        .scale(Scale.FIT)
        .build()
