package com.alvarorevilla.showscout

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

/** Hosts the features' entries; the saved back stack survives rotation and process death. */
@Composable
internal fun ShowScoutApp() {
    val backStack = rememberNavBackStack(SearchKey)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.popUnlessRoot() },
        transitionSpec = { pushTransition() },
        popTransitionSpec = { popTransition() },
        predictivePopTransitionSpec = { popTransition() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider { showsEntries(backStack) }
    )
}
