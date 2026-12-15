package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.lifecycle.viewModelScope
import com.alvarorevilla.showscout.core.architecture.presentation.BaseMviViewModel
import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import com.alvarorevilla.showscout.core.architecture.presentation.LatestAttemptRunner
import com.alvarorevilla.showscout.core.architecture.presentation.loadWithSkeleton
import com.alvarorevilla.showscout.core.architecture.presentation.retryConnectivityErrors
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetShowUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.common.linkFailedEffect
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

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
     * Load attempts of [showId]: the first on [onInitialize], one more per Retry. The runner the
     * search planner uses: a Retry cancels the running load in the call (its request included) and
     * an answer of a replaced attempt is dropped even if already on its way, so only the last
     * attempt can reach the screen. *Rejected:* a flow of attempt numbers with `flatMapLatest`
     * only, whose replaced answer still landed after a Retry tapped while it was being delivered.
     */
    private val attempts = LatestAttemptRunner(showId)

    override fun onInitialize() {
        attempts.results(::loadShow)
            .onEach(::dispatch)
            .launchIn(viewModelScope)
    }

    /**
     * Automatic recovery: back online after a connectivity error → reload once, through the same
     * Retry as the button (as search does). Only while the screen is observed: nobody gets a
     * request they cannot see. `Starting` and `Loading` are the load in flight: its outcome alone
     * may use a reconnection's retry. One constant names it: a Retry only shows on an error, so no
     * load here starts while another one runs. The state follows the connectivity, so the error
     * promises a retry only while offline.
     */
    override suspend fun whileObserved(isReturning: Boolean) = coroutineScope {
        launch { followConnectivity() }
        networkMonitor.retryConnectivityErrors(
            isReturning = isReturning,
            visibleContent = reducedState.map { state -> state.content },
            errorOf = { content -> (content as? DetailContent.Error)?.cause },
            loadInFlight = { content ->
                Unit.takeIf {
                    content == DetailContent.Starting || content == DetailContent.Loading
                }
            },
            retry = { attempts.replace(showId) }
        )
    }

    /**
     * The monitor's value in the state while observed, so a network error says it retries by itself
     * only while offline: the retry runs on a reconnection, and none is coming while online. Its
     * own subscription, apart from the retry's: a repeated value only repeats a state, it never
     * retries. A flow that completes (no `ConnectivityManager`, or the system refused the callback)
     * can never report a reconnection, so the state is then online and the note never promises a
     * retry that nothing would run; only a normal completion, since a cancelled one means the
     * screen is no longer observed. *Rejected:* one more parameter of `retryConnectivityErrors`,
     * which would mix the note into the retry rule shared by every screen; keeping the last value
     * after the flow ends, which would leave the note on every network error for the whole session;
     * a monitor contract that its flow never ends, which no screen could check.
     */
    private suspend fun followConnectivity() = networkMonitor.isOnline
        .onCompletion { cause -> if (cause == null) emit(true) }
        .collect { isOnline -> dispatch(DetailResult.ConnectivityChanged(isOnline)) }

    /**
     * Every reduced state, for a test that must see each reduction in the call (the Retry race at
     * every interleaving): [state] passes through `stateIn` on the main thread, a task later, so a
     * test reading it could miss a state that was replaced before that task ran. *Rejected:*
     * reflection on the base class's private state; widening `reducedState` for every screen.
     */
    internal val reducedStates: StateFlow<DetailState> get() = reducedState

    override fun onEvent(event: DetailEvent) = when (event) {
        DetailEvent.RetryClicked -> attempts.replace(showId)

        // Also the recovery of NotFound: going back is the only thing that can help.
        DetailEvent.BackClicked -> sendEffect(DetailEffect.NavigateBack)

        DetailEvent.LinkFailed -> sendEffect(linkFailedEffect(DetailEffect::DisplayMessage))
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

    /**
     * One load of [id] as a cold flow, so the runner can cancel it. The skeleton stays until the
     * poster is ready too (the preloader caps the wait), and shows only if both take longer than
     * the loading delay. Errors arrive as `Outcome.Failure`: nothing is caught here.
     */
    private fun loadShow(id: Int): Flow<DetailResult> = channelFlow {
        val result = imagePreloader.loadWithSkeleton(
            request = { getShow(id) },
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
