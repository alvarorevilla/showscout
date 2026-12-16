package com.alvarorevilla.showscout.feature.settings.domain.model

import kotlin.test.assertEquals
import org.junit.Test

/** The settings resolve the theme through their mode: the chosen one, or the system's. */
class AppSettingsTest {

    @Test
    fun `GIVEN a dark system WHEN each mode resolves the theme THEN only Light is not dark`() {
        // When
        val resolved = listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark)
            .map { mode -> AppSettings(mode).isDark(systemDark = true) }

        // Then
        assertEquals(listOf(true, false, true), resolved)
    }

    @Test
    fun `GIVEN a light system WHEN each mode resolves the theme THEN only Dark is dark`() {
        // When
        val resolved = listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark)
            .map { mode -> AppSettings(mode).isDark(systemDark = false) }

        // Then
        assertEquals(listOf(false, false, true), resolved)
    }
}
