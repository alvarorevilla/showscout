package com.alvarorevilla.showscout.feature.shows.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * [name], from the tapped row, fills the top bar until the show loads. See decision "Detail
 * title".
 */
@Serializable
internal data class DetailKey(val showId: Int, val name: String) : NavKey
