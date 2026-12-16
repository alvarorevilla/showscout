package com.alvarorevilla.showscout.architecture

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

private const val NOT_NULL_ASSERTION = "!!"
private const val QUOTE = '"'

/** `${...}` not preceded by a backslash (`\${` is an escaped dollar, plain text). */
private const val TEMPLATE_EXPRESSION_PATTERN = "(?<!\\\\)\\$\\{[^}]*\\}"
private const val VIOLATIONS_MESSAGE =
    "`!!` is forbidden (use ?:, a nullable type, checkNotNull or assertNotNull):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_SEPARATOR = ":"

private val assertion = Regex(Regex.escape(NOT_NULL_ASSERTION))
private val templateExpression = Regex(TEMPLATE_EXPRESSION_PATTERN)

/**
 * No `!!` anywhere, tests and build scripts included. A `!!` turns an unexpected null into a crash
 * without context (in tests, an NPE instead of a failure message). detekt's typed rule
 * (`UnsafeCallOnNullableType`) sees production sources only: it skips tests by default and never
 * reads build scripts, so this test enforces it everywhere: every `.kt` and `.kts` file, ignoring
 * strings, char literals and comments.
 */
class NotNullAssertionRulesTest {

    @Test
    fun `GIVEN every Kotlin file and build script WHEN scanned THEN no not-null assertion`() {
        // Given
        val files = sourceFiles(KOTLIN_EXTENSION, SCRIPT_EXTENSION)
        assertTrue(files.isNotEmpty())

        // When
        val violations = files.flatMap { file ->
            notNullAssertionLines(file.readText()).map {
                "${file.relativeTo(repoRoot)}$LOCATION_SEPARATOR$it"
            }
        }

        // Then
        assertTrue(
            violations.isEmpty(),
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR)
        )
    }

    @Test
    fun `GIVEN code with a real assertion WHEN scanned THEN its line is reported`() {
        // When
        val lines = notNullAssertionLines(CODE_WITH_ASSERTION)

        // Then
        assertEquals(listOf(REAL_ASSERTION_LINE), lines)
    }

    @Test
    fun `GIVEN an assertion inside a string template WHEN scanned THEN it is reported`() {
        // When
        val lines = notNullAssertionLines(CODE_WITH_TEMPLATE_ASSERTION)

        // Then
        assertEquals(listOf(TEMPLATE_ASSERTION_LINE), lines)
    }

    @Test
    fun `GIVEN the operator only inside strings, chars and comments WHEN scanned THEN nothing`() {
        // When
        val lines = notNullAssertionLines(CODE_WITHOUT_ASSERTION)

        // Then
        assertEquals(emptyList(), lines)
    }

    /**
     * 1-based lines with a `!!` in code: outside strings, chars and comments, plus inside the
     * `${...}` expressions of string templates, which are code too.
     *
     * Known limits, documented instead of handled: a `!!` between the inner and the outer end of a
     * nested block comment, or inside a backticked name, would be reported (none exist).
     */
    private fun notNullAssertionLines(text: String): List<Int> {
        val code = text.codeOnly()
        val inCode = assertion.findAll(code).map { it.range.first }
        val inTemplates = kotlinToken.findAll(text)
            .filter { it.value.first() == QUOTE }
            .flatMap { string ->
                templateExpression.findAll(string.value)
                    .filter { NOT_NULL_ASSERTION in it.value }
                    .map { string.range.first + it.range.first }
            }
        return (inCode + inTemplates)
            .map(text::lineAt)
            .distinct()
            .sorted()
            .toList()
    }

    private companion object {
        const val REAL_ASSERTION_LINE = 2
        const val TEMPLATE_ASSERTION_LINE = 2
        const val CODE_WITH_TEMPLATE_ASSERTION =
            "val name: String? = null\nval text = \"Hi \${name!!}\"\n"
        const val CODE_WITH_ASSERTION = "val name: String? = null\nval length = name!!.length\n"
        const val CODE_WITHOUT_ASSERTION = "val text = \"!!\"\n" +
            "val raw = \"\"\"a !! b\"\"\"\n" +
            "// a comment with !!\n" +
            "/* a block with !! */\n" +
            "val escaped = \"\\\${name!!}\"\n" +
            "val bang = '!'\n"
    }
}
