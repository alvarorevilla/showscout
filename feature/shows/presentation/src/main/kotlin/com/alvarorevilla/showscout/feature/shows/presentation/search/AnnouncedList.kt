package com.alvarorevilla.showscout.feature.shows.presentation.search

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
 * A list that says how many shows it holds ("10 shows") as a polite live region: the rows replace
 * the skeleton without moving focus off the field, so TalkBack users hear that they arrived, after
 * what they are typing. The count sits on a box around the list, not on the list itself: a live
 * region is announced again whenever its content changes, and the list's content changes on every
 * scroll. *Rejected:* an announcement sent from code (`announceForAccessibility`, deprecated, and
 * spoken even over other speech).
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
