package com.alvarorevilla.showscout.theme

import android.app.UiModeManager
import androidx.appcompat.app.AppCompatDelegate
import kotlin.test.assertEquals
import org.junit.Test

/**
 * The stored choice becomes the same night mode for the activity and for the system (the splash on
 * Android 12+): dark, light, or the system's when nothing is stored.
 */
class NightModeTest {

    @Test
    fun `GIVEN dark stored WHEN mapped THEN night for the activity and the system`() {
        // When
        val modes = appCompatNightMode(darkTheme = true) to systemNightMode(darkTheme = true)

        // Then
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES to UiModeManager.MODE_NIGHT_YES, modes)
    }

    @Test
    fun `GIVEN light stored WHEN mapped THEN not night for the activity and the system`() {
        // When
        val modes = appCompatNightMode(darkTheme = false) to systemNightMode(darkTheme = false)

        // Then
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO to UiModeManager.MODE_NIGHT_NO, modes)
    }

    @Test
    fun `GIVEN nothing stored WHEN mapped THEN both follow the system`() {
        // When
        val modes = appCompatNightMode(darkTheme = null) to systemNightMode(darkTheme = null)

        // Then
        assertEquals(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM to UiModeManager.MODE_NIGHT_AUTO,
            modes
        )
    }
}
