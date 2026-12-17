package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.testing.ScoutScreenshots
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A skeleton line takes the height of the text line it stands for, at any font scale. */
@RunWith(AndroidJUnit4::class)
class ScoutSkeletonLineTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun renderBodyLine(): Dp {
        var lineHeight = 0.dp
        composeRule.setContent {
            ScoutTheme {
                val style = ScoutTheme.typography.bodyMedium
                lineHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
                ScoutSkeletonLine(style, barHeight = BAR_HEIGHT, Modifier.testTag(LINE))
            }
        }
        return lineHeight
    }

    @Test
    fun `GIVEN a text style WHEN its skeleton line is drawn THEN as tall as one line of it`() {
        // When
        val lineHeight = renderBodyLine()

        // Then
        composeRule.onNodeWithTag(LINE).assertHeightIsEqualTo(lineHeight)
    }

    @Test
    @Config(fontScale = ScoutScreenshots.LARGE_FONT_SCALE)
    fun `GIVEN a large font WHEN a skeleton line is drawn THEN it grows with the text`() {
        // When
        val lineHeight = renderBodyLine()

        // Then: taller than the same line at the normal scale, so the font scale really applies
        composeRule.onNodeWithTag(LINE).assertHeightIsEqualTo(lineHeight)
        assertTrue(lineHeight > BODY_LINE_AT_NORMAL_SCALE)
    }

    private companion object {
        const val LINE = "line"
        val BAR_HEIGHT = 14.dp

        /** Material's `bodyMedium` line height, 20 sp, at a font scale of 1. */
        val BODY_LINE_AT_NORMAL_SCALE = 20.dp
    }
}
