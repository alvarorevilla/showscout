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
 * Owner report: the splash was graphite even with the phone in light mode. It follows the day/night
 * mode now: off-white with dark amber in light, graphite with amber in dark.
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
        assertEquals(
            app(DesignSystemR.color.scout_off_white) to app(DesignSystemR.color.scout_amber_dark),
            splashColors()
        )
    }

    @Test
    @Config(qualifiers = DARK_MODE)
    fun `GIVEN dark mode WHEN the splash shows THEN graphite with amber`() {
        assertEquals(
            app(DesignSystemR.color.scout_graphite) to app(DesignSystemR.color.scout_amber),
            splashColors()
        )
    }

    private fun app(color: Int) =
        ApplicationProvider.getApplicationContext<Context>().getColor(color)
}

private const val LIGHT_MODE = "notnight"
private const val DARK_MODE = "night"
