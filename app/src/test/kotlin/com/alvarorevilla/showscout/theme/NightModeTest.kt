package com.alvarorevilla.showscout.theme

import android.app.UiModeManager
import androidx.appcompat.app.AppCompatDelegate
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import kotlin.test.assertEquals
import org.junit.Test

/**
 * The theme mode becomes the same night mode for the activity and for the system (the splash on
 * Android 12+): dark, light, or the system's for System.
 */
class NightModeTest {

    @Test
    fun `GIVEN Dark WHEN mapped THEN night for the activity and the system`() {
        // When
        val modes = appCompatNightMode(ThemeMode.Dark) to systemNightMode(ThemeMode.Dark)

        // Then
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES to UiModeManager.MODE_NIGHT_YES, modes)
    }

    @Test
    fun `GIVEN Light WHEN mapped THEN not night for the activity and the system`() {
        // When
        val modes = appCompatNightMode(ThemeMode.Light) to systemNightMode(ThemeMode.Light)

        // Then
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO to UiModeManager.MODE_NIGHT_NO, modes)
    }

    @Test
    fun `GIVEN System WHEN mapped THEN both follow the system`() {
        // When
        val modes = appCompatNightMode(ThemeMode.System) to systemNightMode(ThemeMode.System)

        // Then
        assertEquals(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM to UiModeManager.MODE_NIGHT_AUTO,
            modes
        )
    }
}
