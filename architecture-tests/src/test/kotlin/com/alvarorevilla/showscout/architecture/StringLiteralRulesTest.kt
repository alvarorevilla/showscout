package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

/** String-template parts that only reference values: `$NAME` or `${expression}`. */
private const val INTERPOLATION_PATTERN = "\\$\\{[^}]*\\}|\\$[A-Za-z_][A-Za-z0-9_]*"

private const val QUOTE = '"'
private const val VIOLATIONS_MESSAGE = "String literals must be named constants (const val):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LINE_SEPARATOR = ":"
private const val LITERAL_SEPARATOR = "  "

/** Scanner samples: a constant, a bare literal on line 2, and a template of other values. */
private const val CONST_DECLARATION = "const val NAME = \"value\""
private const val BARE_LITERAL = "val a = 1\nval name = \"value\""
private const val BARE_LITERAL_LINE = 2
private const val BARE_LITERAL_VALUE = "\"value\""
private const val PURE_TEMPLATE = "val key = \"\$NAME\${index}\""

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
    fun `GIVEN all Kotlin sources WHEN scanning string literals THEN each is a named constant`() {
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

    @Test
    fun `GIVEN a literal inside a const val WHEN scanned THEN nothing is reported`() {
        // When
        val found = literalsOutside(CONST_DECLARATION, constants = listOf(CONST_DECLARATION))

        // Then
        assertEquals(emptyList(), found)
    }

    @Test
    fun `GIVEN a bare literal WHEN scanned THEN reported with its line`() {
        // When
        val found = literalsOutside(BARE_LITERAL, constants = emptyList())

        // Then
        assertEquals(listOf(BARE_LITERAL_LINE to BARE_LITERAL_VALUE), found)
    }

    @Test
    fun `GIVEN a template of other values only WHEN scanned THEN nothing is reported`() {
        // When
        val found = literalsOutside(PURE_TEMPLATE, constants = emptyList())

        // Then
        assertEquals(emptyList(), found)
    }

    /** Locations of the literals in [file] that are neither constants nor pure templates. */
    private fun literalsOutsideConstants(file: KoFileDeclaration): List<String> {
        val constants = file.properties(includeNested = true)
            .filter { it.hasConstModifier }
            .map { it.text }
        return literalsOutside(file.text, constants).map { (line, literal) ->
            "${file.path}$LINE_SEPARATOR$line$LITERAL_SEPARATOR$literal"
        }
    }

    /** Line and text of each literal in [text] outside [constants] that is not a pure template. */
    private fun literalsOutside(text: String, constants: List<String>): List<Pair<Int, String>> {
        // Blank out constant declarations, keeping offsets and line breaks for line numbers.
        val code = constants.fold(text) { code, constant ->
            code.replace(constant, constant.blanked())
        }
        return kotlinToken.findAll(code)
            .filter { it.value.first() == QUOTE } // comments and char literals are not strings
            .filterNot { it.value.isPureTemplate() }
            .map { match -> code.lineAt(match.range.first) to match.value }
            .toList()
    }

    /** `"$KEY$index"` only composes other values, so it adds no new string. */
    private fun String.isPureTemplate(): Boolean =
        length > 2 && interpolation.replace(trim(QUOTE), String()).isEmpty()
}
