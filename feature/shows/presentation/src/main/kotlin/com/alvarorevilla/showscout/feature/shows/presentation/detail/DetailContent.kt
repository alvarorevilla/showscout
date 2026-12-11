package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.core.ui.error.ErrorUi

/** The single visible body of the detail screen. */
internal sealed interface DetailContent {
    /**
     * The first 150 ms of a load: nothing is drawn yet, so a cached show appears directly instead
     * of flashing the skeleton.
     */
    data object Starting : DetailContent

    /** The load takes longer than 150 ms: the skeleton. */
    data object Loading : DetailContent

    data class Success(val show: ShowDetailUiModel) : DetailContent

    /** `NotFound` maps to `Recovery.GoBack`: the screen offers Back instead of Retry. */
    data class Error(val error: ErrorUi) : DetailContent
}
