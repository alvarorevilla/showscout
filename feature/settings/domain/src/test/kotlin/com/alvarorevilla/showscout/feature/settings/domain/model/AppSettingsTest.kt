package com.alvarorevilla.showscout.feature.settings.domain.model

import kotlin.test.assertEquals
import org.junit.Test

/** The one place the rule lives: the stored theme, or the system's while nothing is stored. */
class AppSettingsTest {

    @Test
    fun `GIVEN nothing stored WHEN the theme is resolved THEN the system's`() {
        assertEquals(true, AppSettings(darkTheme = null).isDark(systemDark = true))
        assertEquals(false, AppSettings(darkTheme = null).isDark(systemDark = false))
    }

    @Test
    fun `GIVEN a stored theme WHEN the theme is resolved THEN the stored one, whatever the system`() {
        assertEquals(true, AppSettings(darkTheme = true).isDark(systemDark = false))
        assertEquals(false, AppSettings(darkTheme = false).isDark(systemDark = true))
    }
}
