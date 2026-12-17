package com.alvarorevilla.showscout.core.ui.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSnackbarState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shows a message resource on [snackbarState] in the route's own coroutine, so the next effect
 * never waits for the snackbar; a newer message replaces it. See decision "Effect handler".
 */
@Composable
fun rememberMessageShower(snackbarState: ScoutSnackbarState): (messageRes: Int) -> Unit {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    return remember(snackbarState, resources, scope) {
        var shown: Job? = null
        { messageRes ->
            // Canceling the older show dismisses it, or drops it from Material's queue
            shown?.cancel()
            shown = scope.launch { snackbarState.show(resources.getString(messageRes)) }
        }
    }
}
