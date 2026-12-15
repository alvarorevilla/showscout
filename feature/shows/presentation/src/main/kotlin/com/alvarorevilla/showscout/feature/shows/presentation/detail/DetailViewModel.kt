package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.loadWithSkeleton
import com.alvarorevilla.showscout.core.architecture.presentation.retryConnectivityErrors
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetShowUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.common.linkFailedEffect
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

/**
 * Detail screen. [showId] comes from navigation at runtime, so it is assisted: typed, non-null and
 * impossible to forget; the use case and the monitor come from Hilt. Only the id travels: the show
 * is read from the repository (and its detail cache), so the screen also works after process death.
 * Internal, like its [DetailResult]s: only this module's route creates it.
 */
@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
internal class DetailViewModel @AssistedInject constructor(
    @Assisted private val showId: Int,
    private val getShow: GetShowUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<DetailState, DetailEvent, DetailResult, DetailEffect>(
    DetailState()
) {

    /**
     * Load attempts: the first on [onInitialize], one more per Retry. Each new value replaces the
     * running load through `flatMapLatest`, which cancels it (its request included), so only the
     * last attempt can reach the screen; the same pipeline as the search's loads. *Rejected:* a
     * manual `Job` cancelled by hand, with an `ensureActive` guard before dispatching.
     */
    private val attempts = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onInitialize() {
        attempts
            .flatMapLatest { loadShow() }
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /**
     * Automatic recovery: back online after a connectivity error → reload once, through the same
     * Retry as the button (as search does). Only while the screen is observed: nobody gets a
     * request they cannot see.
     */
    override suspend fun whileObserved(isReturning: Boolean) =
        networkMonitor.retryConnectivityErrors(
            returning = isReturning,
            visibleError = { (currentState.content as? DetailContent.Error)?.cause },
            retry = { onEvent(DetailEvent.Retry) }
        )

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.Retry -> attempts.update { attempt -> attempt + 1 }

        // Also the recovery of NotFound: going back is the only thing that can help.
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(linkFailedEffect(DetailEffect::ShowMessage))
    }

    override fun reduce(state: DetailState, result: DetailResult): DetailState = when (result) {
        DetailResult.Loading -> state.copy(content = DetailContent.Loading)

        is DetailResult.Loaded -> state.copy(
            content = DetailContent.Success(result.show.toDetailUiModel())
        )

        is DetailResult.Failed -> state.copy(
            content = DetailContent.Error(result.error)
        )
    }

    /**
     * One load as a cold flow, so `flatMapLatest` can cancel it. The skeleton stays until the
     * poster is ready too (the preloader caps the wait), and shows only if both take longer than
     * the loading delay. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun loadShow(): Flow<DetailResult> = channelFlow {
        val result = imagePreloader.loadWithSkeleton(
            request = { getShow(showId) },
            imagesOf = { show -> listOfNotNull(show.posterLargeUrl) },
            onLoading = { send(DetailResult.Loading) },
            onSuccess = DetailResult::Loaded,
            onFailure = DetailResult::Failed
        )
        send(result)
    }

    /** Used by the navigation entry through `hiltViewModel(creationCallback = …)`. */
    @AssistedFactory
    interface Factory {
        fun create(showId: Int): DetailViewModel
    }
}
