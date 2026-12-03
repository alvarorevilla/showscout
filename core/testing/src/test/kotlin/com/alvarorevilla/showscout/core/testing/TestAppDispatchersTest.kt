package com.alvarorevilla.showscout.core.testing

import kotlin.test.assertSame
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Test

/** Spec A2: every dispatcher is the given test dispatcher. */
class TestAppDispatchersTest {

    @Test
    fun `GIVEN a test dispatcher WHEN creating TestAppDispatchers THEN io, default and main are it`() {
        // Given
        val testDispatcher = StandardTestDispatcher()

        // When
        val dispatchers = TestAppDispatchers(testDispatcher)

        // Then
        assertSame(testDispatcher, dispatchers.io)
        assertSame(testDispatcher, dispatchers.default)
        assertSame(testDispatcher, dispatchers.main)
    }
}
