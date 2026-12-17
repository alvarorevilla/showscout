package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember

/** A screen's transient messages, so features never touch Material's host. */
@Stable
class ScoutSnackbarState internal constructor(internal val host: SnackbarHostState) {
    /** Suspends until [message] is dismissed; canceling the call removes it. */
    suspend fun show(message: String) {
        host.showSnackbar(message)
    }
}

@Composable
fun rememberScoutSnackbarState(): ScoutSnackbarState = remember {
    ScoutSnackbarState(SnackbarHostState())
}
