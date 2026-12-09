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
 * Owner review: the colors Android draws outside Compose (window, system bars, splash, launcher icon)
 * belong to the theme, not to MainActivity, and must never drift from it.
 */
@RunWith(AndroidJUnit4::class)
class ScoutSystemColorsTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `GIVEN light or dark WHEN the window background is asked THEN the theme's background`() {
        assertEquals(
            ScoutLightColorScheme.background.toArgb(),
            ScoutSystemColors.windowBackground(dark = false)
        )
        assertEquals(
            ScoutDarkColorScheme.background.toArgb(),
            ScoutSystemColors.windowBackground(dark = true)
        )
    }

    @Test
    fun `GIVEN light or dark WHEN the navigation bar scrim is asked THEN the background, translucent`() {
        assertEquals(LIGHT_SCRIM, ScoutSystemColors.navigationBarScrim(dark = false))
        assertEquals(DARK_SCRIM, ScoutSystemColors.navigationBarScrim(dark = true))
    }

    @Test
    fun `GIVEN the brand XML colors WHEN read THEN the same as the theme's`() {
        assertEquals(ScoutDarkColorScheme.primary.toArgb(), context.getColor(R.color.scout_amber))
        assertEquals(
            ScoutLightColorScheme.primary.toArgb(),
            context.getColor(R.color.scout_amber_dark)
        )
        assertEquals(
            ScoutDarkColorScheme.background.toArgb(),
            context.getColor(R.color.scout_graphite)
        )
        assertEquals(
            ScoutLightColorScheme.background.toArgb(),
            context.getColor(R.color.scout_off_white)
        )
    }

    private companion object {
        /** Off-white at 90 % and graphite at 50 %: the 3-button navigation bar over the content. */
        const val LIGHT_SCRIM = 0xE6FAFAF8.toInt()
        const val DARK_SCRIM = 0x80121212.toInt()
    }
}
