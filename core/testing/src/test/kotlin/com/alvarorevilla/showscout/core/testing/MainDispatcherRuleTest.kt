package com.alvarorevilla.showscout.core.testing

import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/** Spec A1: `Dispatchers.Main` is the rule's standard test dispatcher during the test. */
class MainDispatcherRuleTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `GIVEN the rule WHEN launching on Main THEN it runs only when the scheduler advances`() =
        runTest(mainDispatcherRule.testDispatcher) {
            // Given
            var ran = false
            launch(Dispatchers.Main) { ran = true }
            val ranBeforeAdvancing = ran

            // When
            advanceUntilIdle()

            // Then
            assertFalse(ranBeforeAdvancing)
            assertTrue(ran)
        }
}
