package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.error.ErrorUi
import com.alvarorevilla.showscout.core.ui.error.toErrorUi

/** The single visible body of the detail screen. */
internal sealed interface DetailContent {
    /**
     * The start of a load, before the loading delay (`LOADING_DELAY_MS`): nothing is drawn yet, so
     * a cached show appears directly instead of flashing the skeleton.
     */
    data object Starting : DetailContent

    /** The load takes longer than the loading delay: the skeleton. */
    data object Loading : DetailContent

    data class Success(val show: ShowDetailUiModel) : DetailContent

    /**
     * The load failed with [cause], kept so the ViewModel decides the automatic retry from the
     * domain error; [errorUi] is what the screen draws. `NotFound` maps to `Recovery.GoBack`: the
     * screen offers Back instead of Retry. *Rejected:* keeping only the [ErrorUi], which would
     * make the render model the source of the retry rule.
     */
    data class Error(val cause: DataError) : DetailContent {
        /**
         * Message and recovery to draw. Mapped once, not on every read; derived, so not part of
         * equality.
         */
        val errorUi: ErrorUi = cause.toErrorUi()
    }
}
