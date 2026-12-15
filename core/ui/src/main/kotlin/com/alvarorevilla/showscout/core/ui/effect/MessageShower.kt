package com.alvarorevilla.showscout.core.ui.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSnackbarState
import kotlinx.coroutines.launch

/**
 * How a route shows a `DisplayMessage` effect: the string resource on [snackbarState]. Each message
 * runs in the route's own coroutine, because a snackbar waits until it is dismissed (about 4 s) and
 * `ObserveEffects` handlers must not wait: the next effect (a navigation) goes at once. *Rejected:*
 * each route keeping its own scope, resources and `launch`, three lines copied per screen.
 */
@Composable
public fun rememberMessageShower(snackbarState: ScoutSnackbarState): (messageRes: Int) -> Unit {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    return remember(snackbarState, resources, scope) {
        { messageRes -> scope.launch { snackbarState.show(resources.getString(messageRes)) } }
    }
}
