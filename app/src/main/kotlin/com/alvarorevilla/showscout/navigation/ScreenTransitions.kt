package com.alvarorevilla.showscout.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

/** Material's medium duration: long enough to read as movement, short enough not to wait for it. */
private const val SLIDE_MS = 300

/**
 * Opening a screen: it comes in from the right and pushes the current one out to the left. Both
 * move a full width, so they sit side by side and never overlap (Navigation 3's default crossfade
 * showed the list through the detail). Decision "Screen transitions".
 */
internal fun AnimatedContentTransitionScope<*>.pushTransition(): ContentTransform =
    slideInHorizontally(tween(SLIDE_MS)) { fullWidth -> fullWidth } togetherWith
        slideOutHorizontally(tween(SLIDE_MS)) { fullWidth -> -fullWidth }

/**
 * Going back, the reverse: the screen leaves to the right and the previous one returns from the
 * left.
 */
internal fun AnimatedContentTransitionScope<*>.popTransition(): ContentTransform =
    slideInHorizontally(tween(SLIDE_MS)) { fullWidth -> -fullWidth } togetherWith
        slideOutHorizontally(tween(SLIDE_MS)) { fullWidth -> fullWidth }
