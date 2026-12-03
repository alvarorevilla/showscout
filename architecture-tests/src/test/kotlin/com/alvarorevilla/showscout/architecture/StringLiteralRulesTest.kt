package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kotlin sources only; Gradle scripts (`.kts`) declare build configuration, not code. */
private const val KOTLIN_EXTENSION = ".kt"

/** A Kotlin string literal: raw (`"""…"""`) or regular, with escapes. */
private const val STRING_LITERAL_PATTERN = "\"\"\"[\\s\\S]*?\"\"\"|\"(?:[^\"\\\\\\n]|\\\\.)*\""

/** String-template parts that only reference values: `$NAME` or `${expression}`. */
private const val INTERPOLATION_PATTERN = "\\$\\{[^}]*\\}|\\$[A-Za-z_][A-Za-z0-9_]*"

/** Comments, where text is documentation and not code. */
private const val BLOCK_COMMENT_PATTERN = "/\\*[\\s\\S]*?\\*/"
private const val LINE_COMMENT_PATTERN = "//[^\\n]*"

private const val QUOTE = '"'
private const val NEW_LINE = '\n'
private const val BLANK = ' '
private const val VIOLATIONS_MESSAGE = "String literals must be named constants (const val):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_FORMAT = "%s:%d  %s"

private val stringLiteral = Regex(STRING_LITERAL_PATTERN)
private val interpolation = Regex(INTERPOLATION_PATTERN)
private val blockComment = Regex(BLOCK_COMMENT_PATTERN)
private val lineComment = Regex(LINE_COMMENT_PATTERN)

/**
 * Owner rule: every string in code is a named constant, tests included; user-visible text lives in
 * `strings.xml`. detekt only catches duplicates, so this test enforces the rule itself.
 *
 * A literal is allowed only inside a `const val` declaration, or when it is a pure template of
 * other values (`"$KEY$index"`).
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
        // Blank out (keeping offsets and line breaks) what may legitimately contain literals.
        file.properties(includeNested = true)
            .filter { it.hasConstModifier }
            .forEach { constant -> code = code.blankOut(constant.text) }
        code = blockComment.replace(code) { it.value.blanked() }
        code = lineComment.replace(code) { it.value.blanked() }

        return stringLiteral.findAll(code)
            .filterNot { it.value.isPureTemplate() }
            .map { match ->
                val line = code.substring(0, match.range.first).count { it == NEW_LINE } + 1
                LOCATION_FORMAT.format(file.path, line, match.value)
            }
            .toList()
    }

    /** `"$KEY$index"` only composes other values, so it adds no new string. */
    private fun String.isPureTemplate(): Boolean =
        interpolation.replace(trim(QUOTE), String()).isEmpty() && length > 2

    private fun String.blankOut(segment: String): String = replace(segment, segment.blanked())

    private fun String.blanked(): String =
        map { char -> if (char == NEW_LINE) NEW_LINE else BLANK }.joinToString(String())
}
