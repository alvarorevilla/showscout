package com.alvarorevilla.showscout.feature.shows.presentation.detail

import app.cash.turbine.test
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.presentation.LOADING_DELAY_MS
import com.alvarorevilla.showscout.core.common.network.NetworkMonitor
import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.testing.collectStates
import com.alvarorevilla.showscout.core.ui.error.Recovery
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetShowUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Loading by id with virtual time; the repository is a fake with a configurable delay.
 */
class DetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeShowRepository()
    private val networkMonitor = TestNetworkMonitor(online = true)
    private val imagePreloader = FakeImagePreloader()
    private lateinit var viewModel: DetailViewModel

    /**
     * After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel =
            DetailViewModel(SHOW_ID, GetShowUseCase(repository), networkMonitor, imagePreloader)
    }

    private val content get() = viewModel.state.value.content

    /** Starts the screen (it loads on first observation) and records every content. */
    private fun TestScope.subscribe(): List<DetailContent> =
        collectStates(viewModel.state) { it.content }

    @Test
    fun `GIVEN an id WHEN the screen is observed THEN that show is loaded and shown`() = runTest {
        // Given
        repository.detailResult = Outcome.Success(aShow(id = SHOW_ID, name = NAME))

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(listOf(SHOW_ID), repository.requestedIds)
        assertEquals(NAME, assertIs<DetailContent.Success>(content).show.name)
    }

    @Test
    fun `GIVEN a show with a poster WHEN loaded THEN Loading until the poster is ready`() =
        runTest {
            // Given
            repository.detailResult = Outcome.Success(aShow(id = SHOW_ID, posterLargeUrl = POSTER))
            imagePreloader.delayMs = SLOW_POSTER_MS

            // When
            subscribe()
            advanceTimeBy(SLOW_POSTER_MS - 1)
            runCurrent()
            val whilePreloading = content
            advanceUntilIdle()

            // Then
            assertEquals(DetailContent.Loading, whilePreloading)
            assertIs<DetailContent.Success>(content)
            assertEquals(listOf(listOf(POSTER)), imagePreloader.batches)
        }

    @Test
    fun `GIVEN a slow poster WHEN Retry THEN only the last load is shown`() = runTest {
        // Given
        repository.detailResult =
            Outcome.Success(aShow(id = SHOW_ID, name = NAME, posterLargeUrl = POSTER))
        imagePreloader.delayMs = SLOW_POSTER_MS
        val contents = subscribe()
        advanceTimeBy(FAST_MS)

        // When
        imagePreloader.delayMs = NO_DELAY
        repository.detailResult =
            Outcome.Success(aShow(id = SHOW_ID, name = OTHER_NAME, posterLargeUrl = POSTER))
        viewModel.onEvent(DetailEvent.RetryClicked)
        advanceUntilIdle()

        // Then: the first load, still waiting for its poster, never reached the screen
        assertEquals(OTHER_NAME, assertIs<DetailContent.Success>(content).show.name)
        assertTrue(contents.filterIsInstance<DetailContent.Success>().none { it.show.name == NAME })
    }

    @Test
    fun `GIVEN an answer on its way WHEN Retry any number of tasks later THEN it never lands`() =
        runTest {
            // Given: for each interleaving, the first answer is released and the Retry is that
            // many main-thread tasks behind it (a tap arriving while the answer is delivered)
            val lateInterleavings = (0..INTERLEAVINGS).filter { tasksBehind ->
                val repository = FakeShowRepository()
                val imagePreloader = FakeImagePreloader(delayMs = FIRST_ANSWER_MS)
                val viewModel = DetailViewModel(
                    SHOW_ID,
                    GetShowUseCase(repository),
                    networkMonitor,
                    imagePreloader
                )
                repository.detailResult =
                    Outcome.Success(aShow(id = SHOW_ID, name = NAME, posterLargeUrl = POSTER))
                val reduced = mutableListOf<DetailContent>()
                var reducedBeforeRetry = 0
                val screen = launch {
                    launch { viewModel.state.collect {} }
                    // Every reduction, in the call: `state` passes through `stateIn` a task later
                    launch(UnconfinedTestDispatcher(testScheduler)) {
                        viewModel.reducedStates.collect { reduced += it.content }
                    }
                }
                runCurrent()
                repository.detailResult =
                    Outcome.Success(aShow(id = SHOW_ID, name = OTHER_NAME, posterLargeUrl = POSTER))
                imagePreloader.delayMs = NO_DELAY

                // When
                launch {
                    delay(FIRST_ANSWER_MS)
                    repeat(tasksBehind) { yield() }
                    reducedBeforeRetry = reduced.size
                    viewModel.onEvent(DetailEvent.RetryClicked)
                }
                advanceTimeBy(FIRST_ANSWER_MS + SETTLED_MS)
                screen.cancel()

                // Then (below): after the Retry, only its own answer reaches the reducer
                reduced.drop(reducedBeforeRetry)
                    .filterIsInstance<DetailContent.Success>()
                    .map { it.show.name } != listOf(OTHER_NAME)
            }

            // Then
            assertEquals(emptyList(), lateInterleavings)
        }

    @Test
    fun `GIVEN a show without a poster WHEN loaded THEN nothing is preloaded`() = runTest {
        // Given
        repository.detailResult = Outcome.Success(aShow(id = SHOW_ID, posterLargeUrl = null))

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), imagePreloader.batches)
    }

    @Test
    fun `GIVEN a failure WHEN loaded THEN nothing is preloaded`() = runTest {
        // Given
        repository.detailResult = Outcome.Failure(DataError.Network)

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), imagePreloader.batches)
    }

    @Test
    fun `GIVEN nobody observes WHEN created THEN nothing is loaded`() = runTest {
        // When
        advanceUntilIdle()

        // Then
        assertEquals(emptyList(), repository.requestedIds)
        assertEquals(DetailContent.Starting, content)
    }

    @Test
    fun `GIVEN a fast answer WHEN loading THEN Loading is never shown`() = runTest {
        // Given
        repository.detailDelayMs = FAST_MS
        repository.detailResult = Outcome.Success(aShow())

        // When
        val contents = subscribe()
        advanceUntilIdle()

        // Then
        assertFalse(DetailContent.Loading in contents)
        assertIs<DetailContent.Success>(content)
    }

    @Test
    fun `GIVEN a slow answer WHEN loading THEN Starting, Loading after 150 ms, then Success`() =
        runTest {
            // Given
            repository.detailDelayMs = SLOW_MS
            repository.detailResult = Outcome.Success(aShow())
            subscribe()

            // When
            advanceTimeBy(LOADING_DELAY_MS - 1)
            runCurrent()
            val justBefore = content
            advanceTimeBy(ACROSS_LOADING_DELAY_MS)
            runCurrent()
            val justAfter = content
            advanceUntilIdle()

            // Then
            assertEquals(DetailContent.Starting, justBefore)
            assertEquals(DetailContent.Loading, justAfter)
            assertIs<DetailContent.Success>(content)
        }

    @Test
    fun `GIVEN a failure WHEN loading THEN Error with message and recovery`() = runTest {
        // Given
        repository.detailResult = Outcome.Failure(DataError.Server(SERVER_ERROR))

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(DetailContent.Error(DataError.Server(SERVER_ERROR)), content)
    }

    @Test
    fun `GIVEN a failure WHEN Retry THEN it loads again`() = runTest {
        // Given
        repository.detailResult = Outcome.Failure(DataError.Unknown)
        subscribe()
        advanceUntilIdle()
        repository.detailResult = Outcome.Success(aShow())

        // When
        viewModel.onEvent(DetailEvent.RetryClicked)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(SHOW_ID, SHOW_ID), repository.requestedIds)
        assertIs<DetailContent.Success>(content)
    }

    @Test
    fun `GIVEN a slow retry WHEN Retry again THEN the first is cancelled and the last wins`() =
        runTest {
            // Given
            repository.detailResult = Outcome.Failure(DataError.Unknown)
            subscribe()
            advanceUntilIdle()
            repository.detailDelayMs = SLOW_MS
            repository.detailResult = Outcome.Success(aShow())
            viewModel.onEvent(DetailEvent.RetryClicked)
            advanceTimeBy(FAST_MS)

            // When
            viewModel.onEvent(DetailEvent.RetryClicked)
            advanceTimeBy(SLOW_MS - 1)
            runCurrent()
            val whileSecondRuns = content
            advanceUntilIdle()

            // Then
            assertEquals(listOf(SHOW_ID), repository.cancelledIds)
            assertEquals(DetailContent.Loading, whileSecondRuns)
            assertIs<DetailContent.Success>(content)
        }

    @Test
    fun `GIVEN the show no longer exists WHEN loading THEN Error offering Back`() = runTest {
        // Given
        repository.detailResult = Outcome.Failure(DataError.NotFound)

        // When
        subscribe()
        advanceUntilIdle()

        // Then
        assertEquals(Recovery.GoBack, assertIs<DetailContent.Error>(content).errorUi.recovery)
    }

    @Test
    fun `GIVEN the device offline WHEN a network error shows THEN the state says offline`() =
        runTest {
            // Given
            networkMonitor.setOnline(false)
            repository.detailResult = Outcome.Failure(DataError.Network)

            // When
            subscribe()
            advanceUntilIdle()

            // Then: the reconnection will retry, so the screen may say so
            assertIs<DetailContent.Error>(content)
            assertTrue(viewModel.state.value.isOffline)
        }

    @Test
    fun `GIVEN the device online WHEN a network error shows THEN the state says online`() =
        runTest {
            // Given: offline when the screen appears, online before the load fails
            networkMonitor.setOnline(false)
            repository.detailResult = Outcome.Failure(DataError.Network)
            repository.detailDelayMs = IN_FLIGHT_MS
            subscribe()
            runCurrent()
            val whileOffline = viewModel.state.value.isOffline
            networkMonitor.setOnline(true)

            // When
            advanceUntilIdle()

            // Then: the state followed the monitor; no reconnection is coming now, so the screen
            // must not promise a retry
            assertTrue(whileOffline)
            assertIs<DetailContent.Error>(content)
            assertFalse(viewModel.state.value.isOffline)
        }

    @Test
    fun `GIVEN a monitor that stops after offline WHEN a network error shows THEN not offline`() =
        runTest {
            // Given: the system refused the connectivity callback; no reconnection can be seen
            val viewModel = DetailViewModel(
                SHOW_ID,
                GetShowUseCase(repository),
                StoppedOfflineMonitor,
                imagePreloader
            )
            repository.detailResult = Outcome.Failure(DataError.Network)

            // When
            collectStates(viewModel.state) { it.content }
            advanceUntilIdle()

            // Then: no automatic retry is coming, so the screen must not promise one
            assertIs<DetailContent.Error>(viewModel.state.value.content)
            assertFalse(viewModel.state.value.isOffline)
        }

    @Test
    fun `GIVEN a network error while offline WHEN back online THEN the state says online`() =
        runTest {
            // Given
            networkMonitor.setOnline(false)
            repository.detailResult = Outcome.Failure(DataError.Network)
            subscribe()
            advanceUntilIdle()

            // When
            networkMonitor.setOnline(true)
            advanceUntilIdle()

            // Then
            assertFalse(viewModel.state.value.isOffline)
        }

    @Test
    fun `GIVEN a network error WHEN back online THEN it reloads by itself`() = runTest {
        // Given
        repository.detailResult = Outcome.Failure(DataError.Network)
        subscribe()
        advanceUntilIdle()
        repository.detailResult = Outcome.Success(aShow())

        // When
        networkMonitor.reconnect(this)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(SHOW_ID, SHOW_ID), repository.requestedIds)
        assertIs<DetailContent.Success>(content)
    }

    @Test
    fun `GIVEN a network error and no observer WHEN the connection returns THEN no request`() =
        runTest {
            // Given: the screen saw the error, then left more than 5 s ago (state no longer shared)
            repository.detailResult = Outcome.Failure(DataError.Network)
            val screen = launch { viewModel.state.collect {} }
            advanceUntilIdle()
            screen.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)
            repository.detailResult = Outcome.Success(aShow())

            // When
            networkMonitor.reconnect(this)
            advanceUntilIdle()

            // Then
            assertEquals(listOf(SHOW_ID), repository.requestedIds)
        }

    @Test
    fun `GIVEN a network error and a reconnection while away WHEN observed again THEN one retry`() =
        runTest {
            // Given: the error seen, the screen left, and the connection back while nobody watched
            repository.detailResult = Outcome.Failure(DataError.Network)
            val screen = launch { viewModel.state.collect {} }
            advanceUntilIdle()
            screen.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)
            networkMonitor.reconnect(this)
            runCurrent()
            repository.detailResult = Outcome.Success(aShow())

            // When: the user comes back
            val back = launch { viewModel.state.collect {} }
            advanceUntilIdle()
            back.cancel()

            // Then
            assertEquals(listOf(SHOW_ID, SHOW_ID), repository.requestedIds)
        }

    @Test
    fun `GIVEN a request in flight WHEN reconnected before its network error THEN one retry`() =
        runTest {
            // Given: the connection drops and returns while the request runs
            repository.detailResult = Outcome.Failure(DataError.Network)
            repository.detailDelayMs = IN_FLIGHT_MS
            subscribe()
            advanceTimeBy(FAST_MS)
            networkMonitor.setOnline(false)
            runCurrent()
            advanceTimeBy(FAST_MS)
            networkMonitor.setOnline(true)
            runCurrent()

            // When: its network error lands after the reconnection, and the retry fails the same
            // way
            advanceUntilIdle()

            // Then: retried once, then it waits for the next reconnection (no loop while online)
            assertEquals(listOf(SHOW_ID, SHOW_ID), repository.requestedIds)
            assertEquals(DetailContent.Error(DataError.Network), content)
        }

    @Test
    fun `GIVEN a reconnection before the skeleton WHEN its error lands THEN one retry`() = runTest {
        // Given: the connection drops and returns while the detail is still Starting
        repository.detailResult = Outcome.Failure(DataError.Network)
        repository.detailDelayMs = IN_FLIGHT_MS
        subscribe()
        advanceTimeBy(STARTING_STEP_MS)
        networkMonitor.setOnline(false)
        runCurrent()
        advanceTimeBy(STARTING_STEP_MS)
        networkMonitor.setOnline(true)
        runCurrent()

        // When: the same load turns into the skeleton, then its network error lands
        advanceUntilIdle()

        // Then: Starting and Loading are one load, so its error is retried once
        assertEquals(listOf(SHOW_ID, SHOW_ID), repository.requestedIds)
        assertEquals(DetailContent.Error(DataError.Network), content)
    }

    @Test
    fun `GIVEN a network error while online WHEN nothing changes THEN no extra request`() =
        runTest {
            // Given
            repository.detailResult = Outcome.Failure(DataError.Network)

            // When: the monitor's first value is the current state, not a reconnection
            subscribe()
            advanceUntilIdle()

            // Then
            assertEquals(listOf(SHOW_ID), repository.requestedIds)
        }

    @Test
    fun `GIVEN a server error WHEN back online THEN no automatic reload`() = runTest {
        // Given
        repository.detailResult = Outcome.Failure(DataError.Server(SERVER_ERROR))
        subscribe()
        advanceUntilIdle()

        // When
        networkMonitor.reconnect(this)
        advanceUntilIdle()

        // Then
        assertEquals(listOf(SHOW_ID), repository.requestedIds)
    }

    @Test
    fun `GIVEN Back WHEN clicked THEN one NavigateBack effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(DetailEvent.BackClicked)

            // Then
            assertEquals(DetailEffect.NavigateBack, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `GIVEN a link no app can open WHEN reported THEN a message effect`() = runTest {
        viewModel.effect.test {
            // When
            viewModel.onEvent(DetailEvent.LinkFailed)

            // Then
            assertEquals(DetailEffect.DisplayMessage(R.string.error_no_app_for_link), awaitItem())
        }
    }

    private companion object {
        const val OTHER_NAME = "FROM (updated)"
        const val POSTER = "https://static.tvmaze.com/poster_large.jpg"
        const val SLOW_POSTER_MS = 1_000L
        const val SHOW_ID = 54723
        const val NAME = "FROM"
        const val SERVER_ERROR = 503

        /** Past the 5 s `WhileSubscribed` timeout: the state is no longer shared. */
        const val UPSTREAM_STOPPED_MS = 6_000L
        const val FAST_MS = 100L
        const val NO_DELAY = 0L

        /** From 1 ms before the loading delay to 1 ms after it. */
        const val ACROSS_LOADING_DELAY_MS = 2L
        const val SLOW_MS = 2_000L

        /**
         * A request still running when the connection drops (at 100 ms) and returns (at 200 ms).
         */
        const val IN_FLIGHT_MS = 500L

        /** Drop at 40 ms and return at 80 ms: both before the 150 ms skeleton, while Starting. */
        const val STARTING_STEP_MS = 40L

        /** The poster of the first load is ready at 100 ms: its answer is released then. */
        const val FIRST_ANSWER_MS = 100L

        /** Long enough for the Retry's answer, well within the 5 s sharing timeout. */
        const val SETTLED_MS = 1_000L

        /** How many main-thread tasks behind the released answer the Retry is tried at. */
        const val INTERLEAVINGS = 12

        /** Offline once, then its flow completes: the monitor without a system callback. */
        val StoppedOfflineMonitor = object : NetworkMonitor {
            override val isOnline: Flow<Boolean> = flowOf(false)
        }
    }
}
