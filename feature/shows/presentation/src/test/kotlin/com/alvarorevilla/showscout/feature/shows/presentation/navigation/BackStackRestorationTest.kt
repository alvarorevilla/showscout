package com.alvarorevilla.showscout.feature.shows.presentation.navigation

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Spec A3: the back stack goes through `rememberNavBackStack`'s real saver (the one used on
 * rotation and process death) and comes back with the same screens.
 */
@RunWith(AndroidJUnit4::class)
class BackStackRestorationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN search and a detail WHEN the state is saved and restored THEN the same back stack`() {
        // Given
        val restorationTester = StateRestorationTester(composeRule)
        var backStack: NavBackStack<NavKey>? = null
        restorationTester.setContent {
            backStack =
                rememberNavBackStack(SearchKey, DetailKey(SHOW_ID, NAME))
        }
        composeRule.runOnIdle { checkNotNull(backStack).add(DetailKey(OTHER_ID, NAME)) }

        // When
        backStack = null
        restorationTester.emulateSavedInstanceStateRestore()

        // Then
        composeRule.runOnIdle {
            assertEquals(
                listOf(SearchKey, DetailKey(SHOW_ID, NAME), DetailKey(OTHER_ID, NAME)),
                checkNotNull(backStack).toList()
            )
        }
    }

    private companion object {
        const val SHOW_ID = 54723
        const val NAME = "FROM"
        const val OTHER_ID = 4771
    }
}
