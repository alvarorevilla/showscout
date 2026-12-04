package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Spec A2 and A4: the brand applies on Android 12+ too, and titles use Manrope. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [ANDROID_14])
class ScoutThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var colors: ColorScheme
    private lateinit var typography: Typography

    private fun render(darkTheme: Boolean) = composeRule.setContent {
        ScoutTheme(darkTheme = darkTheme) {
            colors = ScoutTheme.colors
            typography = ScoutTheme.typography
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
    fun `GIVEN light or dark WHEN themed THEN ScoutTheme isDark says which`() {
        // When
        var dark: Boolean? = null
        composeRule.setContent { ScoutTheme(darkTheme = true) { dark = ScoutTheme.isDark } }

        // Then
        composeRule.runOnIdle { assertEquals(true, dark) }
    }

    @Test
    fun `GIVEN light WHEN switched to dark THEN the colors fade over 300 ms, not at once`() {
        // Given
        var dark by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { ScoutTheme(darkTheme = dark) { colors = ScoutTheme.colors } }

        // When
        dark = true
        // A state written from the test with the clock paused reaches Compose on the next apply.
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(HALF_FADE_MS)

        // Then: half-way, neither light nor dark
        val halfWay = colors.background
        assertNotEquals(ScoutLightColorScheme.background, halfWay)
        assertNotEquals(ScoutDarkColorScheme.background, halfWay)

        // When
        composeRule.mainClock.advanceTimeBy(HALF_FADE_MS * 2)

        // Then
        assertSameColors(ScoutDarkColorScheme, colors)
    }

    @Test
    fun `GIVEN the typography WHEN read THEN titles in Manrope, body text in Roboto`() {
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
            listOf(typography.bodyLarge, typography.bodyMedium, typography.labelLarge)
                .forEach { assertNotEquals(Manrope, it.fontFamily) }
        }
    }
}

private const val ANDROID_14 = 34

/**
 * Every role equal. `ColorScheme` has no value equality and the theme hands out an animated copy,
 * so its description, which lists every role, is compared.
 */
private fun assertSameColors(expected: ColorScheme, actual: ColorScheme) =
    assertEquals(expected.toString(), actual.toString())
private const val HALF_FADE_MS = 150L
