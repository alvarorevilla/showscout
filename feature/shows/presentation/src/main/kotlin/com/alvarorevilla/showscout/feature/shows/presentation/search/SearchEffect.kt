package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.annotation.StringRes

internal sealed interface SearchEffect {
    /** [name] fills the detail's top bar until the show loads. */
    data class NavigateToDetail(val showId: Int, val name: String) : SearchEffect

    data class DisplayMessage(@StringRes val messageRes: Int) : SearchEffect
}
