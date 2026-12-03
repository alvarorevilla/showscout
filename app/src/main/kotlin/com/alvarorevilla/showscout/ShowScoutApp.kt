package com.alvarorevilla.showscout

import androidx.compose.runtime.Composable
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchRoute

/**
 * App shell. Until the Navigation 3 host arrives (#14) it shows the search screen alone; tapping a
 * result does nothing yet because the detail screen does not exist.
 */
@Composable
internal fun ShowScoutApp() {
    SearchRoute(onShowClick = {})
}
