package com.alvarorevilla.showscout.core.ui.effect

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Spec A7: effects are consumed only while the screen is visible (STARTED), once and in order, so
 * a navigation effect is never handled in the background nor lost.
 */
@RunWith(AndroidJUnit4::class)
class ObserveEffectsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val owner = TestLifecycleOwner()
    private val effects = Channel<Int>(Channel.UNLIMITED)
    private val received = mutableListOf<Int>()

    @Before
    fun setUp() {
        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.CREATED }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                ObserveEffects(effects.receiveAsFlow()) { received += it }
            }
        }
    }

    @Test
    fun `GIVEN effects sent while stopped WHEN started THEN each is delivered once, in order`() {
        // Given
        effects.trySend(FIRST)
        effects.trySend(SECOND)
        composeRule.waitForIdle()
        assertEquals(emptyList(), received)

        // When
        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
        composeRule.waitForIdle()

        // Then
        assertEquals(listOf(FIRST, SECOND), received)
    }

    @Test
    fun `GIVEN a started screen that stops WHEN an effect arrives THEN it waits for the next start`() {
        // Given
        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
        effects.trySend(FIRST)
        composeRule.waitForIdle()
        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.CREATED }

        // When
        effects.trySend(SECOND)
        composeRule.waitForIdle()
        val whileStopped = received.toList()
        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.STARTED }
        composeRule.waitForIdle()

        // Then
        assertEquals(listOf(FIRST), whileStopped)
        assertEquals(listOf(FIRST, SECOND), received)
    }

    /** A lifecycle the test moves by hand. */
    private class TestLifecycleOwner : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private companion object {
        const val FIRST = 1
        const val SECOND = 2
    }
}
