package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import kotlin.test.assertTrue
import org.junit.Test

/** String-template parts that only reference values: `$NAME` or `${expression}`. */
private const val INTERPOLATION_PATTERN = "\\$\\{[^}]*\\}|\\$[A-Za-z_][A-Za-z0-9_]*"

private const val QUOTE = '"'
private const val VIOLATIONS_MESSAGE = "String literals must be named constants (const val):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_FORMAT = "%s:%d  %s"

private val interpolation = Regex(INTERPOLATION_PATTERN)

/**
 * Every string in code is a named constant, tests included; user-visible text lives in
 * `strings.xml`. detekt only catches duplicates, so this test enforces the rule itself.
 *
 * A literal is allowed only inside a `const val` declaration, or when it is a pure template of
 * other values (`"$KEY$index"`). Comments and char literals are ignored.
 */
class StringLiteralRulesTest {

    @Test
    fun `GIVEN all Kotlin sources WHEN scanning string literals THEN each one is a named constant`() {
        // Given: Kotlin sources only; Gradle scripts (`.kts`) declare build configuration, not code
        val files = Konsist.scopeFromProject().files.filter { it.extension == KOTLIN_EXTENSION }
        assertTrue(files.isNotEmpty())

        // When
        val violations = files.flatMap(::literalsOutsideConstants)

        // Then
        assertTrue(
            violations.isEmpty(),
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR)
        )
    }

    /** Locations of the literals in [file] that are neither constants nor pure templates. */
    private fun literalsOutsideConstants(file: KoFileDeclaration): List<String> {
        var code = file.text
        // Blank out constant declarations, keeping offsets and line breaks for line numbers.
        file.properties(includeNested = true)
            .filter { it.hasConstModifier }
            .forEach { constant -> code = code.replace(constant.text, constant.text.blanked()) }

        return kotlinToken.findAll(code)
            .filter { it.value.first() == QUOTE } // comments and char literals are not strings
            .filterNot { it.value.isPureTemplate() }
            .map { match ->
                LOCATION_FORMAT.format(file.path, code.lineAt(match.range.first), match.value)
            }
            .toList()
    }

    /** `"$KEY$index"` only composes other values, so it adds no new string. */
    private fun String.isPureTemplate(): Boolean =
        length > 2 && interpolation.replace(trim(QUOTE), String()).isEmpty()
}
