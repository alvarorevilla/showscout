package com.alvarorevilla.showscout.feature.shows.presentation.detail

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.ui.error.ErrorUi
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.ShowDetailUiModel

internal sealed interface DetailContent {
    /** Nothing drawn before the loading delay, so a cached show never flashes the skeleton. */
    data object Starting : DetailContent

    data object Loading : DetailContent

    data class Success(val show: ShowDetailUiModel) : DetailContent

    /**
     * Keeps the domain [cause] for the retry rule; [errorUi] is only drawn. See decision "Retry
     * when online".
     */
    data class Error(val cause: DataError) : DetailContent {
        val errorUi: ErrorUi = cause.toErrorUi()
    }
}
