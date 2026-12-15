package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.Test

/**
 * Material 3 and Coil written in code: an import and a fully qualified use both contain the
 * package. Spaces around the dots are allowed by the language, so they are matched too.
 */
private const val MATERIAL3_PATTERN = "\\bandroidx\\s*\\.\\s*compose\\s*\\.\\s*material3\\b"
private const val COIL_PATTERN = "\\bcoil3\\s*\\."
private val uiLibraries = listOf(MATERIAL3_PATTERN, COIL_PATTERN).map(::Regex)

/**
 * Features build UI only with `Scout*` components: they never use Material 3 or Coil, imported or
 * fully qualified. Checked on the code text (strings and comments left out) rather than on the
 * imports, which a qualified `androidx.compose.material3.Text(...)` would slip past.
 */
class DesignSystemRulesTest {

    @Test
    fun `GIVEN feature files WHEN inspecting code THEN no Material 3 or Coil, imported or qualified`() {
        // Given
        val featureFiles = productionScope.files.filter {
            it.packagee?.name?.startsWith(FEATURE_PACKAGE) == true
        }

        // Then
        featureFiles.assertFalse(strict = true) { file -> usesUiLibrary(file.text) }
    }

    @Test
    fun `GIVEN imports and qualified uses of Material 3 and Coil WHEN scanned THEN all are found`() {
        // When
        val found = USES.filter(::usesUiLibrary)

        // Then
        assertEquals(USES, found)
    }

    @Test
    fun `GIVEN the packages only in strings or comments WHEN scanned THEN nothing`() {
        // When
        val found = usesUiLibrary(NOT_A_USE)

        // Then
        assertFalse(found)
    }

    /** Whether the code of [text] (strings and comments left out) uses Material 3 or Coil. */
    private fun usesUiLibrary(text: String): Boolean {
        val code = text.codeOnly()
        return uiLibraries.any { it.containsMatchIn(code) }
    }

    private companion object {
        const val MATERIAL3_IMPORT = "import androidx.compose.material3.Text\n"
        const val MATERIAL3_QUALIFIED = "androidx.compose.material3.Text(text = title)\n"
        const val MATERIAL3_SPACED = "androidx . compose . material3 . Icon(icon, null)\n"
        const val COIL_IMPORT = "import coil3.compose.AsyncImage\n"
        const val COIL_QUALIFIED = "coil3.compose.AsyncImage(url, null)\n"
        val USES = listOf(
            MATERIAL3_IMPORT,
            MATERIAL3_QUALIFIED,
            MATERIAL3_SPACED,
            COIL_IMPORT,
            COIL_QUALIFIED
        )
        const val NOT_A_USE = "// androidx.compose.material3.Text in a comment\n" +
            "val name = \"coil3.compose.AsyncImage\"\n" +
            "/* androidx.compose.material3 */ ScoutText(text = title)\n"
    }
}
