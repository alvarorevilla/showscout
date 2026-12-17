package com.alvarorevilla.showscout.feature.shows.presentation.navigation

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.feature.shows.testing.FROM_ID
import com.alvarorevilla.showscout.feature.shows.testing.FROM_NAME
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The back stack survives `rememberNavBackStack`'s real saver (rotation, process death). */
@RunWith(AndroidJUnit4::class)
class BackStackRestorationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN search and a detail WHEN saved and restored THEN the same back stack`() {
        // Given
        val restorationTester = StateRestorationTester(composeRule)
        var backStack: NavBackStack<NavKey>? = null
        restorationTester.setContent {
            backStack =
                rememberNavBackStack(SearchKey, DetailKey(FROM_ID, FROM_NAME))
        }
        composeRule.runOnIdle { checkNotNull(backStack).add(DetailKey(OTHER_ID, FROM_NAME)) }

        // When
        backStack = null
        restorationTester.emulateSavedInstanceStateRestore()

        // Then
        composeRule.runOnIdle {
            assertEquals(
                listOf(SearchKey, DetailKey(FROM_ID, FROM_NAME), DetailKey(OTHER_ID, FROM_NAME)),
                checkNotNull(backStack).toList()
            )
        }
    }

    private companion object {
        const val OTHER_ID = 4771
    }
}
