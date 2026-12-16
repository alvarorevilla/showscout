package com.alvarorevilla.showscout.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.alvarorevilla.showscout.feature.shows.presentation.navigation.SearchKey
import kotlin.test.assertEquals
import org.junit.Test

/**
 * The host's system Back never pops the last screen: system back pressed together with the detail's
 * top-bar back must not empty the stack (NavDisplay crashes on an empty one).
 */
class BackStackTest {

    @Test
    fun `GIVEN a screen over search WHEN the system back runs twice THEN search remains`() {
        // Given
        val backStack = NavBackStack<NavKey>(SearchKey, OtherScreen)

        // When
        backStack.popUnlessRoot()
        backStack.popUnlessRoot()

        // Then
        assertEquals(listOf<NavKey>(SearchKey), backStack.toList())
    }

    /** Any screen pushed over search: the host does not know the features' keys. */
    private data object OtherScreen : NavKey
}
