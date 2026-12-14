package com.alvarorevilla.showscout

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.R as DesignSystemR
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The splash follows the day/night mode: off-white with dark amber in light, graphite with amber in
 * dark (never graphite with the phone in light mode).
 */
@RunWith(AndroidJUnit4::class)
class SplashThemeTest {

    private fun splashColors(): Pair<Int, Int> {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val splash = ContextThemeWrapper(app, R.style.Theme_ShowScout_Starting)
        val attrs = splash.obtainStyledAttributes(
            intArrayOf(androidx.core.splashscreen.R.attr.windowSplashScreenBackground)
        )
        val background = attrs.getColor(0, 0)
        attrs.recycle()
        return background to app.getColor(R.color.splash_wordmark)
    }

    @Test
    @Config(qualifiers = LIGHT_MODE)
    fun `GIVEN light mode WHEN the splash shows THEN off-white with dark amber`() {
        // When
        val colors = splashColors()

        // Then
        assertEquals(
            resolved(DesignSystemR.color.scout_off_white) to
                resolved(DesignSystemR.color.scout_amber_dark),
            colors
        )
    }

    @Test
    @Config(qualifiers = DARK_MODE)
    fun `GIVEN dark mode WHEN the splash shows THEN graphite with amber`() {
        // When
        val colors = splashColors()

        // Then
        assertEquals(
            resolved(DesignSystemR.color.scout_graphite) to
                resolved(DesignSystemR.color.scout_amber),
            colors
        )
    }

    private fun resolved(color: Int) =
        ApplicationProvider.getApplicationContext<Context>().getColor(color)
}

private const val LIGHT_MODE = "notnight"
private const val DARK_MODE = "night"
