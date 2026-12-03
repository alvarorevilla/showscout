package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kotlin sources only; Gradle scripts (`.kts`) declare build configuration, not code. */
private const val KOTLIN_EXTENSION = ".kt"

/**
 * Tokens scanned in a single pass, in this order: raw strings, strings, char literals, block
 * comments and line comments. Scanning them together means a comment marker written inside a
 * string (as in a URL) belongs to the string, and a quote char literal never opens a string.
 */
private const val TOKEN_PATTERN = "\"\"\"[\\s\\S]*?\"\"\"" +
    "|\"(?:[^\"\\\\\\n]|\\\\.)*\"" +
    "|'(?:[^'\\\\\\n]|\\\\.)*'" +
    "|/\\*[\\s\\S]*?\\*/" +
    "|//[^\\n]*"

/** String-template parts that only reference values: `$NAME` or `${expression}`. */
private const val INTERPOLATION_PATTERN = "\\$\\{[^}]*\\}|\\$[A-Za-z_][A-Za-z0-9_]*"

private const val QUOTE = '"'
private const val NEW_LINE = '\n'
private const val BLANK = ' '
private const val VIOLATIONS_MESSAGE = "String literals must be named constants (const val):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_FORMAT = "%s:%d  %s"

private val token = Regex(TOKEN_PATTERN)
private val interpolation = Regex(INTERPOLATION_PATTERN)

/**
 * Owner rule: every string in code is a named constant, tests included; user-visible text lives in
 * `strings.xml`. detekt only catches duplicates, so this test enforces the rule itself.
 *
 * A literal is allowed only inside a `const val` declaration, or when it is a pure template of
 * other values (`"$KEY$index"`). Comments and char literals are ignored.
 */
class StringLiteralRulesTest {

    @Test
    fun `GIVEN all Kotlin sources WHEN scanning string literals THEN each one is a named constant`() {
        // Given
        val files = Konsist.scopeFromProject().files.filter { it.path.endsWith(KOTLIN_EXTENSION) }

        // When
        val violations = files.flatMap(::literalsOutsideConstants)

        // Then
        assertTrue(
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR),
            violations.isEmpty()
        )
    }

    /** Locations of the literals in [file] that are neither constants nor pure templates. */
    private fun literalsOutsideConstants(file: KoFileDeclaration): List<String> {
        var code = file.text
        // Blank out constant declarations, keeping offsets and line breaks for line numbers.
        file.properties(includeNested = true)
            .filter { it.hasConstModifier }
            .forEach { constant -> code = code.replace(constant.text, constant.text.blanked()) }

        return token.findAll(code)
            .filter { it.value.first() == QUOTE } // comments and char literals are not strings
            .filterNot { it.value.isPureTemplate() }
            .map { match ->
                val line = code.substring(0, match.range.first).count { it == NEW_LINE } + 1
                LOCATION_FORMAT.format(file.path, line, match.value)
            }
            .toList()
    }

    /** `"$KEY$index"` only composes other values, so it adds no new string. */
    private fun String.isPureTemplate(): Boolean =
        length > 2 && interpolation.replace(trim(QUOTE), String()).isEmpty()

    private fun String.blanked(): String =
        map { char -> if (char == NEW_LINE) NEW_LINE else BLANK }.joinToString(String())
}
