package com.alvarorevilla.showscout.core.architecture.presentation

import app.cash.turbine.test
import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The base's contract (reduce, lazy start, effects, observed work), through a minimal counter
 * ViewModel.
 */
class BaseMviViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Owned by the test, so a call made during the base constructor would also be counted. */
    private var initializations = 0

    /** `isReturning` of each run of `whileObserved` started so far, and the runs still running. */
    private val observedRuns = mutableListOf<Boolean>()
    private var observing = 0
    private lateinit var viewModel: CounterViewModel

    /**
     * Created after the rule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel = CounterViewModel()
    }

    @Test
    fun `GIVEN a ViewModel WHEN an event is sent THEN the state is reduced`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            subscribe()

            // When
            viewModel.onEvent(CounterEvent.Increment)
            runCurrent()

            // Then
            assertEquals(INITIAL + 1, viewModel.state.value)
        }

    @Test
    fun `GIVEN no observer WHEN created THEN neither onInitialize nor the observed work runs`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // When
            advanceUntilIdle()

            // Then
            assertEquals(0, initializations)
            assertEquals(emptyList(), observedRuns)
        }

    @Test
    fun `GIVEN a collected state WHEN collected again after a stop THEN onInitialize ran once`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            val first = subscribe()
            first.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)

            // When
            subscribe()

            // Then
            assertEquals(1, initializations)
        }

    @Test
    fun `GIVEN observed work WHEN unobserved for less than 5 s THEN it keeps running`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            val first = subscribe()

            // When
            first.cancel()
            advanceTimeBy(UPSTREAM_ALIVE_MS)

            // Then
            assertEquals(1, observing)
        }

    @Test
    fun `GIVEN observed work WHEN unobserved over 5 s THEN it stops`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            val first = subscribe()

            // When
            first.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)

            // Then
            assertEquals(0, observing)
        }

    @Test
    fun `GIVEN observed work stopped WHEN collected again THEN it runs again, as a return`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            val first = subscribe()
            first.cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)

            // When
            subscribe()

            // Then
            assertEquals(1, observing)
            assertEquals(listOf(false, true), observedRuns)
        }

    @Test
    fun `GIVEN no collector for less than 5 s WHEN an event is sent THEN state still follows it`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given: the upstream is kept alive for 5 s after the last collector leaves
            subscribe().cancel()
            advanceTimeBy(UPSTREAM_ALIVE_MS)

            // When
            viewModel.onEvent(CounterEvent.Increment)
            runCurrent()

            // Then
            assertEquals(INITIAL + 1, viewModel.state.value)
        }

    @Test
    fun `GIVEN no collector for over 5 s WHEN an event is sent THEN state keeps its last value`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given: the upstream has stopped
            subscribe().cancel()
            advanceTimeBy(UPSTREAM_STOPPED_MS)

            // When
            viewModel.onEvent(CounterEvent.Increment)
            runCurrent()

            // Then: updated again only when someone collects
            assertEquals(INITIAL, viewModel.state.value)
            subscribe()
            assertEquals(INITIAL + 1, viewModel.state.value)
        }

    @Test
    fun `GIVEN two effects WHEN collected THEN each arrives once and in order`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given: the route collects effects
            viewModel.effect.test {
                // When
                viewModel.onEvent(CounterEvent.Notify(FIRST_ID))
                viewModel.onEvent(CounterEvent.Notify(SECOND_ID))

                // Then
                assertEquals(CounterEffect.Notified(FIRST_ID), awaitItem())
                assertEquals(CounterEffect.Notified(SECOND_ID), awaitItem())
                expectNoEvents()
            }
        }

    @Test
    fun `GIVEN an effect sent with no collector WHEN collection starts THEN it is delivered`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            viewModel.onEvent(CounterEvent.Notify(FIRST_ID))
            advanceUntilIdle()

            // When: the route starts collecting later
            viewModel.effect.test {
                // Then
                assertEquals(CounterEffect.Notified(FIRST_ID), awaitItem())
            }
        }

    @Test
    fun `GIVEN a reduced state WHEN a side effect reads currentState THEN the latest state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            viewModel.onEvent(CounterEvent.Increment)

            viewModel.effect.test {
                // When
                viewModel.onEvent(CounterEvent.ReportCount)

                // Then
                assertEquals(CounterEffect.Count(INITIAL + 1), awaitItem())
            }
        }

    @Test
    fun `GIVEN no onInitialize WHEN the state is collected THEN the initial state`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            val silent = SilentViewModel()

            // When
            backgroundScope.launch { silent.state.collect {} }
            runCurrent()

            // Then
            assertEquals(INITIAL, silent.state.value)
        }

    @Test
    fun `GIVEN the exposed flows WHEN inspected THEN they are read-only`() {
        // When
        val state = viewModel.state
        val effect = viewModel.effect

        // Then
        assertFalse(state is MutableStateFlow<*>)
        assertFalse(effect is SendChannel<*>)
    }

    /** Collects `state` like the UI does and lets pending work run. */
    private fun TestScope.subscribe() = backgroundScope.launch { viewModel.state.collect {} }
        .also { runCurrent() }

    private sealed interface CounterEvent {
        data object Increment : CounterEvent

        data class Notify(val id: Int) : CounterEvent

        /** Side effect that reads `currentState`, as automatic retry does. */
        data object ReportCount : CounterEvent
    }

    /** What the counter's work produces; only the ViewModel dispatches it. */
    private sealed interface CounterResult {
        data object Incremented : CounterResult
    }

    private sealed interface CounterEffect {
        data class Notified(val id: Int) : CounterEffect

        data class Count(val value: Int) : CounterEffect
    }

    /** Counts its initializations in the test so the tests can see when `onInitialize` runs. */
    private inner class CounterViewModel :
        BaseMviViewModel<Int, CounterEvent, CounterResult, CounterEffect>(INITIAL) {
        override fun onInitialize() {
            initializations++
        }

        override suspend fun whileObserved(isReturning: Boolean) {
            observedRuns += isReturning
            observing++
            try {
                awaitCancellation()
            } finally {
                observing--
            }
        }

        override fun onEvent(event: CounterEvent) = when (event) {
            CounterEvent.Increment -> dispatch(CounterResult.Incremented)
            is CounterEvent.Notify -> sendEffect(CounterEffect.Notified(event.id))
            CounterEvent.ReportCount -> sendEffect(CounterEffect.Count(currentState))
        }

        override fun reduce(state: Int, result: CounterResult): Int = when (result) {
            CounterResult.Incremented -> state + 1
        }
    }

    /** Relies on the default `onInitialize`. */
    private class SilentViewModel :
        BaseMviViewModel<Int, CounterEvent, CounterResult, CounterEffect>(INITIAL) {
        override fun onEvent(event: CounterEvent) = Unit

        override fun reduce(state: Int, result: CounterResult): Int = state
    }

    private companion object {
        const val INITIAL = 0
        const val FIRST_ID = 1
        const val SECOND_ID = 2

        /**
         * Around the 5 s `WhileSubscribed` timeout of the base class (one second before / after
         * it).
         */
        const val UPSTREAM_ALIVE_MS = 4_000L
        const val UPSTREAM_STOPPED_MS = 6_000L
    }
}
