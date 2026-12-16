package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.Test

/** Package of `AppLocale` and `appPluralStringResource`: the only place that chooses a locale. */
private const val LOCALE_PACKAGE = "$CORE_DESIGN_SYSTEM_PACKAGE.locale"

/**
 * What picks or reads a locale in code: `java.util.Locale` (imported or fully qualified), Compose's
 * `Locale` and `LocaleList` (imported, or `Locale.current`), a configuration's `.locales` and
 * `Locale.getDefault`. Spaces around the dots are allowed by the language, so they are matched too.
 */
private const val JAVA_LOCALE_PATTERN = "\\bjava\\s*\\.\\s*util\\s*\\.\\s*Locale\\b"
private const val COMPOSE_LOCALE_PATTERN =
    "\\bandroidx\\s*\\.\\s*compose\\s*\\.\\s*ui\\s*\\.\\s*text\\s*\\.\\s*intl\\s*\\.\\s*Locale"
private const val CURRENT_LOCALE_PATTERN = "\\bLocale(List)?\\s*\\.\\s*current\\b"
private const val CONFIGURATION_LOCALES_PATTERN = "\\.\\s*locales\\b"
private const val DEFAULT_LOCALE_PATTERN = "\\bLocale\\s*\\.\\s*getDefault\\b"
private val localeUses = listOf(
    JAVA_LOCALE_PATTERN,
    COMPOSE_LOCALE_PATTERN,
    CURRENT_LOCALE_PATTERN,
    CONFIGURATION_LOCALES_PATTERN,
    DEFAULT_LOCALE_PATTERN
).map(::Regex)

/**
 * The app is English only, so every date, time and number is formatted with `AppLocale` and every
 * string with a number comes from `appPluralStringResource`. Reading the phone's locale anywhere
 * else would bring "20 feb 2022" or "8,0" back into English screens.
 */
class LocaleRulesTest {

    @Test
    fun `GIVEN production files WHEN inspecting locales THEN only the locale package picks one`() {
        // Given
        val files = productionScope.files.filterNot { it.packagee?.name == LOCALE_PACKAGE }

        // Then
        files.assertFalse(strict = true) { file -> usesLocale(file.text) }
    }

    @Test
    fun `GIVEN each way to read or pick a locale WHEN scanned THEN every one is found`() {
        // When
        val found = LOCALE_USES.filter(::usesLocale)

        // Then
        assertEquals(LOCALE_USES, found)
    }

    @Test
    fun `GIVEN locales only in strings, comments or AppLocale WHEN scanned THEN nothing`() {
        // When
        val found = usesLocale(NOT_A_USE)

        // Then
        assertFalse(found)
    }

    /** Whether the code of [text] (strings and comments left out) reads or picks a locale. */
    private fun usesLocale(text: String): Boolean {
        val code = text.codeOnly()
        return localeUses.any { it.containsMatchIn(code) }
    }

    private companion object {
        const val JAVA_IMPORT = "import java.util.Locale\n"
        const val JAVA_QUALIFIED = "val format = SimpleDateFormat(PATTERN, java.util.Locale.US)\n"
        const val COMPOSE_IMPORT = "import androidx.compose.ui.text.intl.Locale\n"
        const val COMPOSE_LIST_IMPORT = "import androidx.compose.ui.text.intl.LocaleList\n"
        const val COMPOSE_CURRENT = "val language = Locale.current.language\n"
        const val COMPOSE_LIST_CURRENT = "val list = LocaleList.current\n"
        const val CONFIGURATION_LOCALES = "val first = configuration.locales[0]\n"
        const val DEFAULT_LOCALE = "val phone = Locale.getDefault()\n"
        val LOCALE_USES = listOf(
            JAVA_IMPORT,
            JAVA_QUALIFIED,
            COMPOSE_IMPORT,
            COMPOSE_LIST_IMPORT,
            COMPOSE_CURRENT,
            COMPOSE_LIST_CURRENT,
            CONFIGURATION_LOCALES,
            DEFAULT_LOCALE
        )
        const val NOT_A_USE = "// java.util.Locale.getDefault() in a comment\n" +
            "val text = \"Locale.current\"\n" +
            "val date = formatter.withLocale(AppLocale)\n"
    }
}
