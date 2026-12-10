package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/** Package of `AppLocale` and `appResources`: the only place that chooses a locale. */
private const val LOCALE_PACKAGE = "$ROOT_PACKAGE.core.designsystem.locale"
private const val LOCALE_IMPORT = "java.util.Locale"
private const val CONFIGURATION_LOCALES = ".locales"
private const val DEFAULT_LOCALE = "Locale.getDefault"

/**
 * The app is English only, so every date, time and number is formatted with `AppLocale` and every
 * string with a number comes from `appResources()`. Reading the phone's locale anywhere else would
 * bring "20 feb 2022" or "8,0" back into English screens.
 */
class LocaleRulesTest {

    @Test
    fun `GIVEN production files WHEN inspecting locales THEN only the locale package picks one`() {
        // Given
        val files = productionScope.files.filterNot { it.packagee?.name == LOCALE_PACKAGE }

        // Then
        files.assertFalse(strict = false) { file ->
            file.imports.any { it.name == LOCALE_IMPORT } ||
                file.text.contains(CONFIGURATION_LOCALES) ||
                file.text.contains(DEFAULT_LOCALE)
        }
    }
}
