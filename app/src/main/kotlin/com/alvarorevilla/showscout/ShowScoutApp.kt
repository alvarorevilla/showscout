package com.alvarorevilla.showscout

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.alvarorevilla.showscout.feature.shows.presentation.detail.DetailRoute
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchRoute

/**
 * App shell. **Temporary host** until Navigation 3 (#14): search, or the detail of the selected
 * show, with the system Back returning to search. The selected id survives process death.
 */
@Composable
internal fun ShowScoutApp() {
    var selectedShowId by rememberSaveable { mutableStateOf<Int?>(null) }
    val showId = selectedShowId
    if (showId == null) {
        SearchRoute(onShowClick = { selectedShowId = it })
    } else {
        BackHandler { selectedShowId = null }
        DetailRoute(showId = showId, onBack = { selectedShowId = null })
    }
}
