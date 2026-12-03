package com.alvarorevilla.showscout.core.common.dispatchers

import kotlin.test.assertSame
import kotlinx.coroutines.Dispatchers
import org.junit.Test

/** Spec A6: production dispatchers are the platform ones; tests replace them with a TestDispatcher. */
class DefaultAppDispatchersTest {

    @Test
    fun `GIVEN default dispatchers WHEN read THEN they are Dispatchers IO, Default and Main`() {
        // Given
        val dispatchers = DefaultAppDispatchers()

        // When
        val io = dispatchers.io
        val default = dispatchers.default
        val main = dispatchers.main

        // Then
        assertSame(Dispatchers.IO, io)
        assertSame(Dispatchers.Default, default)
        assertSame(Dispatchers.Main, main)
    }
}
