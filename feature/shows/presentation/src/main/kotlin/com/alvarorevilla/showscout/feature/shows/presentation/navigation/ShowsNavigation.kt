package com.alvarorevilla.showscout.feature.shows.presentation.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.alvarorevilla.showscout.feature.shows.presentation.detail.DetailRoute
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchRoute
import kotlinx.serialization.Serializable

/** Start destination. An object: it has no arguments. */
@Serializable
data object SearchKey : NavKey

/**
 * The id, which the detail loads the show by (from the detail cache if opened in the last 5 minutes,
 * else the network), and the [name] already known from the tapped row, so the top bar shows it from
 * the first frame. Small and serializable, so the saved back stack restores both after process
 * death.
 */
@Serializable
data class DetailKey(val showId: Int, val name: String) : NavKey

/**
 * Entries owned by the shows feature: `:app` calls this inside its `entryProvider` and knows
 * nothing about the screens. The only place that changes the back stack for this feature.
 * [searchActions] go at the top right of the search screen; the app gives them (the theme switch),
 * so this feature knows nothing about settings.
 */
fun EntryProviderScope<NavKey>.showsEntries(
    backStack: NavBackStack<NavKey>,
    searchActions: @Composable RowScope.() -> Unit = {}
) {
    entry<SearchKey> {
        SearchRoute(onShowClick = backStack::navigateToDetail, actions = searchActions)
    }
    entry<DetailKey> { key ->
        DetailRoute(showId = key.showId, title = key.name, onBack = { backStack.navigateBack() })
    }
}

/**
 * Opens a detail only from search. A double tap, or two rows tapped before the transition ends,
 * would otherwise push several details; the first one wins.
 */
internal fun NavBackStack<NavKey>.navigateToDetail(showId: Int, name: String) {
    if (lastOrNull() is SearchKey) add(DetailKey(showId, name))
}

/**
 * Leaves a detail. Back is a queued effect and the detail stays tappable during its exit
 * transition, so two quick backs (top bar twice, or after the system back) must not pop search
 * too: Navigation 3 cannot show an empty back stack.
 */
internal fun NavBackStack<NavKey>.navigateBack() {
    if (lastOrNull() is DetailKey) removeLastOrNull()
}
