package com.alvarorevilla.showscout.core.designsystem.theme

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.R
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The colors Android draws outside Compose (window, system bars, splash, launcher icon) belong to
 * the theme, not to MainActivity, and must never drift from it.
 */
@RunWith(AndroidJUnit4::class)
class ScoutSystemColorsTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `GIVEN light or dark WHEN the window background is asked THEN the theme's background`() {
        // When
        val backgrounds = listOf(false, true).map { ScoutSystemColors.windowBackground(dark = it) }

        // Then
        assertEquals(
            listOf(ScoutLightColorScheme.background, ScoutDarkColorScheme.background)
                .map { it.toArgb() },
            backgrounds
        )
    }

    @Test
    fun `GIVEN light or dark WHEN the navigation bar scrim is asked THEN translucent background`() {
        // When
        val scrims = listOf(false, true).map { ScoutSystemColors.navigationBarScrim(dark = it) }

        // Then
        assertEquals(listOf(LIGHT_SCRIM, DARK_SCRIM), scrims)
    }

    @Test
    fun `GIVEN the brand XML colors WHEN read THEN the same as the theme's`() {
        // Given
        val xmlColors = listOf(
            R.color.scout_amber,
            R.color.scout_amber_dark,
            R.color.scout_graphite,
            R.color.scout_off_white
        )

        // When
        val read = xmlColors.map(context::getColor)

        // Then
        assertEquals(
            listOf(
                ScoutDarkColorScheme.primary,
                ScoutLightColorScheme.primary,
                ScoutDarkColorScheme.background,
                ScoutLightColorScheme.background
            ).map { it.toArgb() },
            read
        )
    }

    private companion object {
        /** Off-white at 90 % and graphite at 50 %: the 3-button navigation bar over the content. */
        const val LIGHT_SCRIM = 0xE6FAFAF8.toInt()
        const val DARK_SCRIM = 0x80121212.toInt()
    }
}
