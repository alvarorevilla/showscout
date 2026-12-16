package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.annotation.StringRes

internal sealed interface DetailEffect {
    data object NavigateBack : DetailEffect

    data class DisplayMessage(@StringRes val messageRes: Int) : DetailEffect
}
