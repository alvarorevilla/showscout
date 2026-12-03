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

        // Then
        assertSame(Dispatchers.IO, dispatchers.io)
        assertSame(Dispatchers.Default, dispatchers.default)
        assertSame(Dispatchers.Main, dispatchers.main)
    }
}
