package com.alvarorevilla.showscout.feature.settings.domain.model

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

/** The one place the rule lives: the stored theme, or the system's while nothing is stored. */
class AppSettingsTest {

    @Test
    fun `GIVEN nothing stored WHEN the theme is resolved THEN the system's`() {
        // Given
        val settings = AppSettings(darkTheme = null)

        // When
        val resolved = listOf(true, false).map { settings.isDark(systemDark = it) }

        // Then
        assertEquals(listOf(true, false), resolved)
    }

    @Test
    fun `GIVEN a stored theme WHEN resolved THEN the stored one, whatever the system`() {
        // When
        val dark = AppSettings(darkTheme = true).isDark(systemDark = false)
        val light = AppSettings(darkTheme = false).isDark(systemDark = true)

        // Then
        assertTrue(dark)
        assertFalse(light)
    }
}
