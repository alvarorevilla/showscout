package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.assertTrue

private const val TOUCH_TOO_SMALL = "Touch target below the minimum: "

/** Material's and the accessibility guidelines' minimum touch target. */
private val minTouchTarget: Dp = 48.dp

/** Asserts the touch area (larger than the drawn size in Material) is at least [minTouchTarget] each way. */
fun SemanticsNodeInteraction.assertTouchTargetIsAtLeast(
    density: Density
): SemanticsNodeInteraction {
    val bounds = fetchSemanticsNode().touchBoundsInRoot
    with(density) {
        assertTrue(
            bounds.width.toDp() >= minTouchTarget && bounds.height.toDp() >= minTouchTarget,
            TOUCH_TOO_SMALL + bounds
        )
    }
    return this
}
