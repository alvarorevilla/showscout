package com.alvarorevilla.showscout.feature.settings.domain.model

import kotlin.test.assertEquals
import org.junit.Test

/** The one place the theme rule lives: a chosen mode wins, System follows the phone. */
class ThemeModeTest {

    @Test
    fun `GIVEN System WHEN the theme is resolved THEN the system's`() {
        // When
        val resolved = listOf(true, false).map { systemDark -> ThemeMode.System.isDark(systemDark) }

        // Then
        assertEquals(listOf(true, false), resolved)
    }

    @Test
    fun `GIVEN Dark WHEN the theme is resolved THEN dark, whatever the system`() {
        // When
        val resolved = listOf(true, false).map { systemDark -> ThemeMode.Dark.isDark(systemDark) }

        // Then
        assertEquals(listOf(true, true), resolved)
    }

    @Test
    fun `GIVEN Light WHEN the theme is resolved THEN light, whatever the system`() {
        // When
        val resolved = listOf(true, false).map { systemDark -> ThemeMode.Light.isDark(systemDark) }

        // Then
        assertEquals(listOf(false, false), resolved)
    }
}
