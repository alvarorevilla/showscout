package com.alvarorevilla.showscout

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.alvarorevilla.showscout.feature.shows.presentation.navigation.SearchKey
import com.alvarorevilla.showscout.feature.shows.presentation.navigation.showsEntries
import com.alvarorevilla.showscout.navigation.popTransition
import com.alvarorevilla.showscout.navigation.popUnlessRoot
import com.alvarorevilla.showscout.navigation.pushTransition

/**
 * App shell: hosts the features' navigation entries and knows nothing about their screens. The
 * back stack is saved state (serializable keys), so it survives rotation and process death.
 * [searchActions] (the theme switch) come from the activity, which owns the settings.
 */
@Composable
internal fun ShowScoutApp(searchActions: @Composable RowScope.() -> Unit) {
    val backStack = rememberNavBackStack(SearchKey)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.popUnlessRoot() },
        // Screens slide side by side; the predictive back gesture follows the same path.
        transitionSpec = { pushTransition() },
        popTransitionSpec = { popTransition() },
        predictivePopTransitionSpec = { popTransition() },
        // Per entry: its saveable UI state, and its own ViewModel store, cleared when it is popped.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            // The theme switch goes at the top right of the search screen.
            showsEntries(backStack, searchActions = searchActions)
        }
    )
}
