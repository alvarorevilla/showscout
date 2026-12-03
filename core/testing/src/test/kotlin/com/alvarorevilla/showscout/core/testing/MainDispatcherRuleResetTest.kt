package com.alvarorevilla.showscout.core.testing

import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.assertFailsWith
import kotlinx.coroutines.Dispatchers
import org.junit.Test
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Spec R1: after a test, `Dispatchers.Main` is reset. No rule is active in this class, so the
 * only `setMain` is the one of the rule under test.
 */
class MainDispatcherRuleResetTest {

    @Test
    fun `GIVEN a finished test WHEN the rule ends THEN Dispatchers Main is reset`() {
        // Given
        val rule = MainDispatcherRule()
        val emptyTest = object : Statement() {
            override fun evaluate() = Unit
        }

        // When
        rule.apply(emptyTest, Description.EMPTY).evaluate()

        // Then: on the JVM there is no real main dispatcher once the test one is removed.
        assertFailsWith<IllegalStateException> {
            Dispatchers.Main.isDispatchNeeded(EmptyCoroutineContext)
        }
    }
}
