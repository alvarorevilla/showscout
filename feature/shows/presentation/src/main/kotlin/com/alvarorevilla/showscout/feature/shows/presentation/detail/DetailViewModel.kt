package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.result.fold
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.LOADING_DELAY_MS
import com.alvarorevilla.showscout.core.architecture.presentation.withDelayedLoading
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.common.network.retryWhenOnline
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetShowUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Detail screen. [showId] comes from navigation at runtime, so it is assisted: typed, non-null and
 * impossible to forget; the use case and the monitor come from Hilt. Only the id travels: the show
 * is read from the repository (cached for 5 minutes), so the screen also works after process death.
 */
@HiltViewModel(assistedFactory = DetailViewModel.Factory::class)
class DetailViewModel @AssistedInject constructor(
    @Assisted private val showId: Int,
    private val getShow: GetShowUseCase,
    private val networkMonitor: NetworkMonitor,
    private val imagePreloader: ImagePreloader
) : BaseMviViewModel<DetailState, DetailEvent, DetailEffect>(DetailState()) {

    /** The load in flight; a Retry cancels it, so only the last attempt can update the screen. */
    private var loadJob: Job? = null

    override fun onInitialize() = load()

    /**
     * Automatic recovery: back online after a network error → reload once, through the same Retry as
     * the button (as search does). Only while the screen is observed: nobody gets a request they
     * cannot see.
     */
    override suspend fun whileObserved() {
        val returning = observedBefore
        observedBefore = true
        networkMonitor.retryWhenOnline(
            returning,
            shouldRetry = {
                (currentState.content as? DetailContent.Error)?.error?.retriesWhenOnline ==
                    true
            },
            retry = { onEvent(DetailEvent.Retry) }
        )
    }

    /** Whether the screen was observed before: coming back to it may need the missed retry. */
    private var observedBefore = false

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.Retry -> load()

        // Also the recovery of NotFound: going back is the only thing that can help.
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(
            DetailEffect.ShowMessage(R.string.error_no_app_for_link)
        )

        DetailEvent.Loading, is DetailEvent.Loaded, is DetailEvent.Failed -> dispatch(event)
    }

    override fun reduce(state: DetailState, event: DetailEvent): DetailState = when (event) {
        DetailEvent.Loading -> state.copy(content = DetailContent.Loading)

        is DetailEvent.Loaded -> state.copy(
            content = DetailContent.Success(event.show.toDetailUiModel())
        )

        is DetailEvent.Failed -> state.copy(content = DetailContent.Error(event.error.toErrorUi()))

        DetailEvent.Retry, DetailEvent.BackClicked, DetailEvent.LinkFailed -> state
    }

    /**
     * Cancels the previous load and starts a new one. Loading is shown only if the answer and the
     * poster take longer than [LOADING_DELAY_MS]. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Internal results go straight to the reducer, as in search; `onEvent` is the UI's door.
            val result = withDelayedLoading(onLoading = { dispatch(DetailEvent.Loading) }) {
                getShow(showId).also { outcome ->
                    // The skeleton stays until the poster is ready too (at most 3 s).
                    (outcome as? Outcome.Success)?.value?.posterLargeUrl?.let { poster ->
                        imagePreloader.preload(listOf(poster))
                    }
                }
            }
            // A cancelled load (a newer Retry) never reaches the screen.
            ensureActive()
            dispatch(result.fold(onSuccess = DetailEvent::Loaded, onFailure = DetailEvent::Failed))
        }
    }

    /** Used by the navigation entry through `hiltViewModel(creationCallback = …)`. */
    @AssistedFactory
    interface Factory {
        fun create(showId: Int): DetailViewModel
    }
}
