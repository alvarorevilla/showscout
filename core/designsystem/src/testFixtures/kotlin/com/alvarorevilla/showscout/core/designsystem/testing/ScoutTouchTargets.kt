package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.assertTrue

private const val TOUCH_TOO_SMALL = "Touch target below the minimum: "

/** Material's and the accessibility guidelines' minimum touch target. */
private val minTouchTarget: Dp = 48.dp

/**
 * Asserts the touch area (what a finger can hit, which Material extends beyond the drawn size) is
 * at least [min] wide and high. One helper for every component and screen test. *Rejected:* the
 * stock `assertTouchHeightIsEqualTo` / `assertTouchWidthIsEqualTo`, which check one side and exact
 * equality, not a minimum.
 */
public fun SemanticsNodeInteraction.assertTouchTargetIsAtLeast(
    density: Density,
    min: Dp = minTouchTarget
): SemanticsNodeInteraction {
    val bounds = fetchSemanticsNode().touchBoundsInRoot
    with(density) {
        assertTrue(
            bounds.width.toDp() >= min && bounds.height.toDp() >= min,
            TOUCH_TOO_SMALL + bounds
        )
    }
    return this
}
