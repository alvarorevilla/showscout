package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.annotation.StringRes

/** One-off actions of the detail screen, delivered once; never part of the state. */
internal sealed interface DetailEffect {
    /** Back from the top bar, or the recovery of a `NotFound` error. */
    data object NavigateBack : DetailEffect

    /** Transient message (snackbar), e.g. no app can open an external link. */
    data class DisplayMessage(@StringRes val messageRes: Int) : DetailEffect
}
