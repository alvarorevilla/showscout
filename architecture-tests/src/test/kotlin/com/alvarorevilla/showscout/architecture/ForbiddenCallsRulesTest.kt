package com.alvarorevilla.showscout.architecture

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

private const val GLOBAL_SCOPE_PATTERN = "\\bGlobalScope\\b"
private const val RUN_BLOCKING_PATTERN = "\\brunBlocking\\b"

/** Not `collectAsStateWithLifecycle`: the word boundary stops at `State`. */
private const val COLLECT_AS_STATE_PATTERN = "\\bcollectAsState\\b"
private const val VIOLATIONS_MESSAGE =
    "GlobalScope, runBlocking and collectAsState are forbidden (see code-style.md):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_SEPARATOR = ":"

/**
 * The tests where real Coil threads do the work (testing.md): virtual time cannot wait for them.
 */
private const val IMAGE_LOADER_TEST =
    "app/src/test/kotlin/com/alvarorevilla/showscout/ImageLoaderTest.kt"
private const val COIL_IMAGE_PRELOADER_TEST =
    "app/src/test/kotlin/com/alvarorevilla/showscout/image/CoilImagePreloaderTest.kt"
private const val SCOUT_ASYNC_IMAGE_TEST = "core/designsystem/src/test/kotlin/com/alvarorevilla/" +
    "showscout/core/designsystem/component/ScoutAsyncImageTest.kt"

private val globalScopeCall = Regex(GLOBAL_SCOPE_PATTERN)
private val runBlockingCall = Regex(RUN_BLOCKING_PATTERN)
private val collectAsStateCall = Regex(COLLECT_AS_STATE_PATTERN)
private val runBlockingTests =
    setOf(IMAGE_LOADER_TEST, COIL_IMAGE_PRELOADER_TEST, SCOUT_ASYNC_IMAGE_TEST)

/**
 * The forbidden calls of code-style.md fail the build: `GlobalScope` (never cancelled),
 * `runBlocking` (freezes the thread it runs on; allowed only in the tests listed above, by path)
 * and `collectAsState` (keeps collecting in the background). Every `.kt` and `.kts` file is scanned,
 * ignoring strings, chars and comments. *Rejected:* detekt, whose coroutine rules cover
 * `GlobalScope` only, so the other two would need a second mechanism.
 */
class ForbiddenCallsRulesTest {

    @Test
    fun `GIVEN every Kotlin file and build script WHEN scanned THEN no forbidden call`() {
        // Given
        val files = sourceFiles(KOTLIN_EXTENSION, SCRIPT_EXTENSION)
        assertTrue(files.isNotEmpty())

        // When
        val violations = files.flatMap { file ->
            val path = file.relativeTo(repoRoot).invariantSeparatorsPath
            forbiddenCallLines(file.readText(), runBlockingAllowed = path in runBlockingTests)
                .map { "$path$LOCATION_SEPARATOR$it" }
        }

        // Then
        assertTrue(
            violations.isEmpty(),
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR)
        )
    }

    @Test
    fun `GIVEN the allowlisted tests WHEN read THEN each exists and still blocks`() {
        // When: an entry that no longer blocks shows up, so the list never allows more than needed
        val stale = runBlockingTests.filterNot { path ->
            runBlockingCall.containsMatchIn(repoRoot.resolve(path).readText().codeOnly())
        }

        // Then: the message names each entry that no longer blocks
        assertEquals(emptyList(), stale)
    }

    @Test
    fun `GIVEN each forbidden call in code WHEN scanned THEN its line is reported`() {
        // When
        val lines = forbiddenCallLines(CODE_WITH_CALLS, runBlockingAllowed = false)

        // Then
        assertEquals(FORBIDDEN_LINES, lines)
    }

    @Test
    fun `GIVEN an allowlisted test WHEN scanned THEN only the blocking call is allowed`() {
        // When
        val lines = forbiddenCallLines(CODE_WITH_CALLS, runBlockingAllowed = true)

        // Then
        assertEquals(FORBIDDEN_LINES - RUN_BLOCKING_LINE, lines)
    }

    @Test
    fun `GIVEN strings, comments and the lifecycle call WHEN scanned THEN nothing`() {
        // When
        val lines = forbiddenCallLines(CODE_WITHOUT_CALLS, runBlockingAllowed = false)

        // Then
        assertEquals(emptyList(), lines)
    }

    /**
     * 1-based lines with a forbidden call in code; `runBlocking` skipped if [runBlockingAllowed].
     */
    private fun forbiddenCallLines(text: String, runBlockingAllowed: Boolean): List<Int> {
        val code = text.codeOnly()
        val rules = if (runBlockingAllowed) {
            listOf(globalScopeCall, collectAsStateCall)
        } else {
            listOf(globalScopeCall, runBlockingCall, collectAsStateCall)
        }
        return rules.flatMap { rule -> rule.findAll(code).map { text.lineAt(it.range.first) } }
            .distinct()
            .sorted()
    }

    private companion object {
        const val RUN_BLOCKING_LINE = 3
        val FORBIDDEN_LINES = listOf(1, 2, RUN_BLOCKING_LINE, 4)
        const val CODE_WITH_CALLS = "import kotlinx.coroutines.GlobalScope\n" +
            "fun start() = GlobalScope.launch { }\n" +
            "fun wait() = runBlocking { }\n" +
            "val shown by flow.collectAsState()\n"
        const val CODE_WITHOUT_CALLS = "val text = \"GlobalScope runBlocking collectAsState\"\n" +
            "// never runBlocking on main\n" +
            "/* GlobalScope is never cancelled */\n" +
            "val shown by flow.collectAsStateWithLifecycle()\n"
    }
}
