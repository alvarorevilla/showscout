package com.alvarorevilla.showscout.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

private const val SLIDE_MS = 300

/** Side by side, never overlapping. See decision "Screen transitions". */
internal fun pushTransition(): ContentTransform =
    slideInHorizontally(tween(SLIDE_MS)) { fullWidth -> fullWidth } togetherWith
        slideOutHorizontally(tween(SLIDE_MS)) { fullWidth -> -fullWidth }

internal fun popTransition(): ContentTransform =
    slideInHorizontally(tween(SLIDE_MS)) { fullWidth -> -fullWidth } togetherWith
        slideOutHorizontally(tween(SLIDE_MS)) { fullWidth -> fullWidth }
