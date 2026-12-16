package com.alvarorevilla.showscout.theme

import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.R
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutSystemColors
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

/** What Android draws outside Compose follows the system's mode, also after a restyle. */
@RunWith(AndroidJUnit4::class)
class WindowThemeTest {

    // The app's window theme is set before onCreate, as the manifest does for MainActivity.
    private val activity by lazy {
        Robolectric.buildActivity(ComponentActivity::class.java)
            .also { it.get().setTheme(R.style.Theme_ShowScout) }
            .setup()
            .get()
    }
    private val bars get() = WindowInsetsControllerCompat(
        activity.window,
        activity.window.decorView
    )
    private val background get() = (activity.window.decorView.background as ColorDrawable).color

    @Test
    @Config(qualifiers = DARK_SYSTEM)
    fun `GIVEN a dark system WHEN applied THEN light bar icons and a graphite window`() {
        // When
        activity.applyWindowTheme()

        // Then
        assertFalse(bars.isAppearanceLightStatusBars)
        assertFalse(bars.isAppearanceLightNavigationBars)
        assertEquals(ScoutSystemColors.windowBackground(dark = true), background)
    }

    @Test
    @Config(qualifiers = LIGHT_SYSTEM)
    fun `GIVEN a light system WHEN applied THEN dark bar icons and an off-white window`() {
        // When
        activity.applyWindowTheme()

        // Then
        assertTrue(bars.isAppearanceLightStatusBars)
        assertTrue(bars.isAppearanceLightNavigationBars)
        assertEquals(ScoutSystemColors.windowBackground(dark = false), background)
    }

    @Test
    @Config(qualifiers = DARK_SYSTEM)
    fun `GIVEN dark applied WHEN the bars are restyled light THEN applying again restores them`() {
        // Given
        activity.applyWindowTheme()
        bars.isAppearanceLightStatusBars = true
        bars.isAppearanceLightNavigationBars = true

        // When: MainActivity applies it again after each configuration change
        activity.applyWindowTheme()

        // Then
        assertFalse(bars.isAppearanceLightStatusBars)
        assertFalse(bars.isAppearanceLightNavigationBars)
    }
}

private const val LIGHT_SYSTEM = "notnight"
private const val DARK_SYSTEM = "night"
