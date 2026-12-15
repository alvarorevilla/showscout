package com.alvarorevilla.showscout.theme

import android.graphics.drawable.ColorDrawable
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.R
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutSystemColors
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

/**
 * What Android draws outside Compose follows the app's theme, which can differ from the system's
 * (never dark icons on graphite, nor a light navigation bar on a dark app).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = LIGHT_SYSTEM)
class WindowThemeTest {

    // The app's window theme (AppCompat) is set before onCreate, as the manifest does for
    // MainActivity.
    private val activity = Robolectric.buildActivity(AppCompatActivity::class.java)
        .also { it.get().setTheme(R.style.Theme_ShowScout) }
        .setup()
        .get()
    private val bars get() = WindowInsetsControllerCompat(
        activity.window,
        activity.window.decorView
    )
    private val background get() = (activity.window.decorView.background as ColorDrawable).color

    @Test
    fun `GIVEN dark stored, light system WHEN applied THEN dark mode, light icons, graphite`() {
        // When
        WindowTheme(activity).applyTo(AppSettings(ThemeMode.Dark))

        // Then
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, activity.delegate.localNightMode)
        assertFalse(bars.isAppearanceLightStatusBars)
        assertFalse(bars.isAppearanceLightNavigationBars)
        assertEquals(ScoutSystemColors.windowBackground(dark = true), background)
    }

    @Test
    fun `GIVEN light stored WHEN applied THEN light mode, dark bar icons, off-white window`() {
        // When
        WindowTheme(activity).applyTo(AppSettings(ThemeMode.Light))

        // Then
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, activity.delegate.localNightMode)
        assertTrue(bars.isAppearanceLightStatusBars)
        assertTrue(bars.isAppearanceLightNavigationBars)
        assertEquals(ScoutSystemColors.windowBackground(dark = false), background)
    }

    @Test
    fun `GIVEN nothing stored and a light system WHEN applied THEN follow the system, light`() {
        // When
        WindowTheme(activity).applyTo(AppSettings(ThemeMode.System))

        // Then
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, activity.delegate.localNightMode)
        assertTrue(bars.isAppearanceLightStatusBars)
        assertEquals(ScoutSystemColors.windowBackground(dark = false), background)
    }

    @Test
    fun `GIVEN dark applied WHEN the bars are restyled light THEN applying again restores them`() {
        // Given: what AppCompat did on a language change
        val window = WindowTheme(activity)
        window.applyTo(AppSettings(ThemeMode.Dark))
        bars.isAppearanceLightStatusBars = true

        // When: MainActivity re-applies after each configuration change
        window.applyTo(AppSettings(ThemeMode.Dark))

        // Then
        assertFalse(bars.isAppearanceLightStatusBars)
    }
}

private const val LIGHT_SYSTEM = "notnight"
