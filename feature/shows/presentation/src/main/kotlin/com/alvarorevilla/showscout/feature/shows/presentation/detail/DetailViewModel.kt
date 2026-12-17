package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.annotation.VisibleForTesting
import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.presentation.connectivity.retryConnectivityErrors
import com.alvarorevilla.showscout.core.architecture.presentation.loading.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.loading.loadWithSkeleton
import com.alvarorevilla.showscout.core.architecture.presentation.mvi.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.mvi.LatestAttemptRunner
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetShowUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.toDetailUiModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Detail screen of [showId], loaded by id so it also works after process death. */
@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
internal class DetailViewModel @AssistedInject constructor(
    @Assisted private val showId: Int,
    private val getShow: GetShowUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<DetailState, DetailEvent, DetailResult, DetailEffect>(
    DetailState()
) {

    /** One attempt per load; a Retry replaces it. See decision "Detail retry trigger". */
    private val attempts = LatestAttemptRunner(showId)

    override fun onInitialize() {
        attempts.results(::loadShow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /**
     * Back online after a connectivity error runs the same Retry as the button. The load in flight
     * needs no identity: no load here starts while another runs. See decision "Back-online retry".
     */
    override suspend fun whileObserved(isReturning: Boolean) = coroutineScope {
        launch { followConnectivity() }
        networkMonitor.retryConnectivityErrors(
            isReturning = isReturning,
            visibleContent = reducedState.map { state -> state.content },
            errorOf = { content -> (content as? DetailContent.Error)?.cause },
            loadInFlight = { content ->
                val loading =
                    content == DetailContent.Starting || content == DetailContent.Loading
                if (loading) Unit else null
            },
            retry = { attempts.replace(showId) }
        )
    }

    /** Keeps `isOffline` in the state. See decision "Automatic-retry note". */
    private suspend fun followConnectivity() = networkMonitor.isOnline
        .collect { isOnline -> dispatch(DetailResult.ConnectivityChanged(isOnline)) }

    /** Every reduction, for the Retry race test; [state] lags a main-thread task behind. */
    @VisibleForTesting
    val reducedStates: StateFlow<DetailState> get() = reducedState

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.RetryClicked -> attempts.replace(showId)

        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(
            DetailEffect.DisplayMessage(R.string.error_no_app_for_link)
        )
    }

    override fun reduce(state: DetailState, result: DetailResult): DetailState = when (result) {
        DetailResult.Loading -> state.copy(content = DetailContent.Loading)

        is DetailResult.Loaded -> state.copy(
            content = DetailContent.Success(result.show.toDetailUiModel())
        )

        is DetailResult.Failed -> state.copy(
            content = DetailContent.Error(result.error)
        )

        is DetailResult.ConnectivityChanged -> state.copy(isOffline = !result.isOnline)
    }

    /** One load as a cold flow, so the runner can cancel it; the skeleton waits for the poster. */
    private fun loadShow(id: Int): Flow<DetailResult> = imagePreloader.loadWithSkeleton(
        request = { getShow(id) },
        imagesOf = { show -> listOfNotNull(show.posterLargeUrl) },
        loading = DetailResult.Loading,
        onSuccess = DetailResult::Loaded,
        onFailure = DetailResult::Failed
    )

    @AssistedFactory
    interface Factory {
        fun create(showId: Int): DetailViewModel
    }
}
