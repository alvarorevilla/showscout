package com.alvarorevilla.showscout.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.alvarorevilla.showscout.feature.shows.presentation.navigation.DetailKey
import com.alvarorevilla.showscout.feature.shows.presentation.navigation.SearchKey
import kotlin.test.assertEquals
import org.junit.Test

/**
 * The host's system Back never pops the last screen: system back pressed together with the detail's
 * top-bar back must not empty the stack (NavDisplay crashes on an empty one).
 */
class BackStackTest {

    @Test
    fun `GIVEN a detail WHEN the system back runs twice THEN search remains`() {
        // Given
        val backStack = NavBackStack<NavKey>(SearchKey, DetailKey(SHOW_ID, NAME))

        // When
        backStack.popUnlessRoot()
        backStack.popUnlessRoot()

        // Then
        assertEquals(listOf<NavKey>(SearchKey), backStack.toList())
    }

    private companion object {
        const val SHOW_ID = 54723
        const val NAME = "FROM"
    }
}
