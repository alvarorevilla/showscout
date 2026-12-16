package com.alvarorevilla.showscout.core.ui.effect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSnackbarState
import kotlinx.coroutines.launch

/**
 * Shows a message resource on [snackbarState] in the route's own coroutine, so the next effect
 * never waits for the snackbar. See decision "Effect handler".
 */
@Composable
fun rememberMessageShower(snackbarState: ScoutSnackbarState): (messageRes: Int) -> Unit {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    return remember(snackbarState, resources, scope) {
        { messageRes -> scope.launch { snackbarState.show(resources.getString(messageRes)) } }
    }
}
