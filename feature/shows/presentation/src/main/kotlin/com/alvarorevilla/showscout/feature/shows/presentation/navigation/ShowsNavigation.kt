package com.alvarorevilla.showscout.feature.shows.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.alvarorevilla.showscout.feature.shows.presentation.detail.screens.DetailRoute
import com.alvarorevilla.showscout.feature.shows.presentation.search.screens.SearchRoute

/** The shows feature's entries; `:app` knows nothing about the screens. */
fun EntryProviderScope<NavKey>.showsEntries(backStack: NavBackStack<NavKey>) {
    entry<SearchKey> {
        SearchRoute(onShowClick = backStack::navigateToDetail)
    }
    entry<DetailKey> { key ->
        DetailRoute(showId = key.showId, knownName = key.name, onBack = {
            backStack.navigateBack()
        })
    }
}

/** Only from search, so a double tap opens one detail. See decision "Duplicate navigation". */
internal fun NavBackStack<NavKey>.navigateToDetail(showId: Int, name: String) {
    if (lastOrNull() is SearchKey) add(DetailKey(showId, name))
}

/** Only from a detail, so two quick backs never empty the stack (Navigation 3 crashes). */
internal fun NavBackStack<NavKey>.navigateBack() {
    if (lastOrNull() is DetailKey) removeLastOrNull()
}
