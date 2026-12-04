package com.alvarorevilla.showscout.feature.settings.domain.model

import kotlin.test.assertEquals
import org.junit.Test

/** Spec A4: the language the app shows, from its own choice or else the phone's. */
class AppLanguageTest {

    @Test
    fun `GIVEN no app choice WHEN the phone is in Spanish THEN Spanish`() = assertEquals(
        AppLanguage.Spanish,
        AppLanguage.resolve(appTags = NONE, phoneLanguage = SPANISH)
    )

    @Test
    fun `GIVEN no app choice WHEN the phone is in another language THEN English`() = assertEquals(
        AppLanguage.English,
        AppLanguage.resolve(appTags = NONE, phoneLanguage = FRENCH)
    )

    @Test
    fun `GIVEN a regional Spanish choice WHEN resolved THEN Spanish`() = assertEquals(
        AppLanguage.Spanish,
        AppLanguage.resolve(appTags = MEXICAN_SPANISH, phoneLanguage = FRENCH)
    )

    @Test
    fun `GIVEN English chosen WHEN the phone is in Spanish THEN English`() = assertEquals(
        AppLanguage.English,
        AppLanguage.resolve(appTags = ENGLISH, phoneLanguage = SPANISH)
    )

    @Test
    fun `GIVEN each language WHEN asked for the other THEN they swap`() {
        assertEquals(AppLanguage.English, AppLanguage.Spanish.other())
        assertEquals(AppLanguage.Spanish, AppLanguage.English.other())
    }

    private companion object {
        const val NONE = ""
        const val SPANISH = "es"
        const val FRENCH = "fr"
        const val ENGLISH = "en"
        const val MEXICAN_SPANISH = "es-MX"
    }
}
