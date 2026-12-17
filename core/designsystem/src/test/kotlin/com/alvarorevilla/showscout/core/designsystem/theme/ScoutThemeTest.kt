package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The brand applies on Android 12+ too, titles use Manrope, and spacing and corners are shared. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [ANDROID_14])
class ScoutThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var colors: ColorScheme
    private lateinit var typography: Typography
    private lateinit var shapes: Shapes

    private fun render(darkTheme: Boolean) = composeRule.setContent {
        ScoutTheme(darkTheme = darkTheme) {
            colors = ScoutTheme.colors
            typography = ScoutTheme.typography
            shapes = ScoutTheme.shapes
        }
    }

    @Test
    fun `GIVEN Android 14 in light WHEN themed THEN the brand palette, not wallpaper colors`() {
        // When
        render(darkTheme = false)

        // Then
        composeRule.runOnIdle { assertSameColors(ScoutLightColorScheme, colors) }
    }

    @Test
    fun `GIVEN Android 14 in dark WHEN themed THEN the brand palette, not wallpaper colors`() {
        // When
        render(darkTheme = true)

        // Then
        composeRule.runOnIdle { assertSameColors(ScoutDarkColorScheme, colors) }
    }

    @Test
    fun `GIVEN light WHEN switched to dark THEN dark on the next frame, no gray in between`() {
        // Given
        var dark by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { ScoutTheme(darkTheme = dark) { colors = ScoutTheme.colors } }

        // When
        dark = true
        // A state written from the test with the clock paused reaches Compose on the next apply.
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeByFrame()

        // Then: no per-color fade, which would make background and text both mid-gray halfway
        assertSameColors(ScoutDarkColorScheme, colors)
    }

    @Test
    fun `GIVEN the typography WHEN read THEN titles in Manrope, body text in Material's default`() {
        // When
        render(darkTheme = false)

        // Then
        composeRule.runOnIdle {
            // The only bundled weight: any other would be synthesized from it.
            listOf(
                typography.displayLarge,
                typography.displayMedium,
                typography.displaySmall,
                typography.headlineLarge,
                typography.headlineMedium,
                typography.headlineSmall,
                typography.titleLarge,
                typography.titleMedium,
                typography.titleSmall
            ).forEach { style ->
                assertEquals(Manrope, style.fontFamily)
                assertEquals(FontWeight.SemiBold, style.fontWeight)
            }
            // Material's own font (Roboto, the system font on Android), not Manrope.
            val material = Typography()
            assertEquals(
                listOf(material.bodyLarge, material.bodyMedium, material.labelLarge)
                    .map { it.fontFamily },
                listOf(typography.bodyLarge, typography.bodyMedium, typography.labelLarge)
                    .map { it.fontFamily }
            )
        }
    }

    @Test
    fun `GIVEN the theme WHEN its spacing is read THEN one 4 dp grid, smallest first`() {
        // When
        val scale =
            with(ScoutTheme.spacing) { listOf(extraSmall, small, medium, large, extraLarge) }

        // Then
        assertEquals(listOf(4.dp, 8.dp, 12.dp, 16.dp, 24.dp), scale)
    }

    @Test
    fun `GIVEN the theme WHEN its shapes are read THEN corners of 4 and 8 dp`() {
        // When
        render(darkTheme = false)

        // Then
        composeRule.runOnIdle {
            assertEquals(RoundedCornerShape(4.dp), shapes.extraSmall)
            assertEquals(RoundedCornerShape(8.dp), shapes.small)
        }
    }
}

private const val ANDROID_14 = 34

/** `ColorScheme` has no value equality, so its description (every role) is compared. */
private fun assertSameColors(expected: ColorScheme, actual: ColorScheme) =
    assertEquals(expected.toString(), actual.toString())
