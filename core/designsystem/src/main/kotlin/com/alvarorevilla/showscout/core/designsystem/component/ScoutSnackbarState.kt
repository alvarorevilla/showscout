package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember

/**
 * Transient messages of a screen (one-off effects such as "No app can open this link."). Wraps
 * Material's host so features never touch Material types.
 */
@Stable
public class ScoutSnackbarState internal constructor(internal val host: SnackbarHostState) {
    /** Shows [message] and suspends until it is dismissed or replaced. */
    public suspend fun show(message: String) {
        host.showSnackbar(message)
    }
}

/** A [ScoutSnackbarState] that survives recomposition. */
@Composable
public fun rememberScoutSnackbarState(): ScoutSnackbarState = remember {
    ScoutSnackbarState(SnackbarHostState())
}
