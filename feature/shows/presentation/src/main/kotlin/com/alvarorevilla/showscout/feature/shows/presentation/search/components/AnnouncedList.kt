package com.alvarorevilla.showscout.feature.shows.presentation.search.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.alvarorevilla.showscout.core.designsystem.locale.appPluralStringResource
import com.alvarorevilla.showscout.feature.shows.presentation.R

/**
 * Announces "10 shows" from a box around the list, which, unlike the list, does not change on
 * scroll. See decision "Search announcements".
 */
@Composable
internal fun AnnouncedList(
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val description = appPluralStringResource(R.plurals.search_results_count, count, count)
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = description
            }
    ) { content() }
}
