package com.alvarorevilla.showscout.feature.shows.presentation.common

import com.alvarorevilla.showscout.feature.shows.presentation.R

/**
 * The effect for a link no app could open (the TVMaze credit, the official site, IMDb): a message
 * instead of a crash, with the same words on every screen. [showMessage] is the screen's own
 * `DisplayMessage` effect, so each screen keeps its effect type. *Rejected:* each ViewModel naming
 * the string itself, two copies that could drift.
 */
internal fun <F> linkFailedEffect(showMessage: (messageRes: Int) -> F): F =
    showMessage(R.string.error_no_app_for_link)
