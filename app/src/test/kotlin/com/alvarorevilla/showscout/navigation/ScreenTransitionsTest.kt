package com.alvarorevilla.showscout.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Screens slide side by side: halfway, the incoming screen is beside the outgoing one. */
@RunWith(AndroidJUnit4::class)
class ScreenTransitionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val backStack = mutableStateListOf(LIST)

    private fun render() = composeRule.setContent {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            transitionSpec = { pushTransition() },
            popTransitionSpec = { popTransition() },
            predictivePopTransitionSpec = { popTransition() },
            entryProvider = { key -> NavEntry(key) { Box(Modifier.fillMaxSize().testTag(key)) } }
        )
    }

    private fun left(tag: String) =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.left

    private fun right(tag: String) =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.right

    @Test
    fun `GIVEN the list WHEN a detail opens THEN it slides in from the right, side by side`() {
        // Given
        render()
        composeRule.mainClock.autoAdvance = false

        // When
        backStack.add(DETAIL)
        // A state written from the test with the clock paused reaches Compose on the next apply.
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(HALF_WAY_MS)

        // Then
        assertTrue(left(LIST) < 0f, LIST_LEAVES)
        assertTrue(left(DETAIL) > 0f, DETAIL_ENTERS)
        assertTrue(left(DETAIL) >= right(LIST) - TOLERANCE_PX, NO_OVERLAP)
    }

    @Test
    fun `GIVEN the list WHEN a detail opens THEN it is in place after 300 ms`() {
        // Given
        render()
        composeRule.mainClock.autoAdvance = false

        // When
        backStack.add(DETAIL)
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(SLIDE_MS + FRAME_MS)

        // Then
        assertEquals(0f, left(DETAIL), TOLERANCE_PX, DETAIL_IN_PLACE)
    }

    @Test
    fun `GIVEN the list WHEN a detail opens THEN it still moves just before 300 ms`() {
        // Given
        render()
        composeRule.mainClock.autoAdvance = false

        // When
        backStack.add(DETAIL)
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(SLIDE_MS - FRAME_MS)

        // Then
        assertTrue(left(DETAIL) > TOLERANCE_PX, DETAIL_STILL_MOVING)
    }

    @Test
    fun `GIVEN a detail WHEN going back THEN it slides out to the right, side by side`() {
        // Given: the detail opened from the list, as on the phone (push first, then back)
        render()
        backStack.add(DETAIL)
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        // When
        backStack.removeLastOrNull()
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(HALF_WAY_MS)

        // Then
        assertTrue(left(DETAIL) > 0f, DETAIL_LEAVES)
        assertTrue(left(LIST) < 0f, LIST_RETURNS)
        assertTrue(left(DETAIL) >= right(LIST) - TOLERANCE_PX, NO_OVERLAP)
    }

    private companion object {
        const val LIST = "list"
        const val DETAIL = "detail"
        const val HALF_WAY_MS = 150L

        /** The 300 ms slide, pinned: a frame before its end it moves; after it, it is in place. */
        const val SLIDE_MS = 300L

        /** The slide starts on the frame after the change. */
        const val FRAME_MS = 16L
        const val TOLERANCE_PX = 1f
        const val LIST_LEAVES = "the list moves out to the left"
        const val DETAIL_ENTERS = "the detail comes in from the right"
        const val DETAIL_LEAVES = "the detail moves out to the right"
        const val LIST_RETURNS = "the list comes back from the left"
        const val NO_OVERLAP = "no overlap"
        const val DETAIL_IN_PLACE = "the detail has arrived"
        const val DETAIL_STILL_MOVING = "the detail is still on its way"
    }
}
