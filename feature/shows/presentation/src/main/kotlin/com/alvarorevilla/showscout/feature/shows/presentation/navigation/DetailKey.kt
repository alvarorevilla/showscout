package com.alvarorevilla.showscout.feature.shows.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * The id, which the detail loads the show by (from the detail cache while its entry is valid, else
 * the network), and the [name] already known from the tapped row, so the top bar shows it from the
 * first frame. Small and serializable, so the saved back stack restores both after process death.
 */
@Serializable
internal data class DetailKey(val showId: Int, val name: String) : NavKey
