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
import com.alvarorevilla.showscout.navigation.popUnlessRoot

/**
 * App shell: hosts the features' navigation entries and knows nothing about their screens. The
 * back stack is saved state (serializable keys), so it survives rotation and process death.
 * [searchActions] (the language and theme switches) come from the activity, which owns the settings.
 */
@Composable
internal fun ShowScoutApp(searchActions: @Composable RowScope.() -> Unit) {
    val backStack = rememberNavBackStack(SearchKey)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.popUnlessRoot() },
        // Per entry: its saveable UI state, and its own ViewModel store, cleared when it is popped.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        // The language and theme switches at the top right of the main screen.
        entryProvider = entryProvider {
            showsEntries(backStack, searchActions = searchActions)
        }
    )
}
