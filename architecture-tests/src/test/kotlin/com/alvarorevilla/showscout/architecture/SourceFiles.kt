package com.alvarorevilla.showscout.architecture

import java.io.File
import kotlin.test.assertTrue

/** Set by `architecture-tests/build.gradle.kts`: the repository root, for rules that walk files. */
private const val ROOT_DIR_PROPERTY = "showscout.rootDir"

/** Kotlin sources and Gradle scripts, as `File.extension` gives them. */
internal const val KOTLIN_EXTENSION = "kt"
internal const val SCRIPT_EXTENSION = "kts"
internal const val MARKDOWN_EXTENSION = "md"

private const val BUILD_DIR = "build"
private const val GRADLE_DIR = ".gradle"
private const val KOTLIN_DIR = ".kotlin"
private const val GIT_DIR = ".git"
private const val IDEA_DIR = ".idea"

/** Tool state and local worktrees: not this branch's code. */
private const val CLAUDE_DIR = ".claude"
private val skippedDirectories =
    setOf(BUILD_DIR, GRADLE_DIR, KOTLIN_DIR, GIT_DIR, IDEA_DIR, CLAUDE_DIR)

private const val NEW_LINE = '\n'
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_SEPARATOR = ":"
private const val BLANK = ' '

internal val repoRoot: File
    get() = File(checkNotNull(System.getProperty(ROOT_DIR_PROPERTY)))

/** Every file with one of [extensions], skipping build output, tool state and worktrees. */
internal fun sourceFiles(vararg extensions: String): List<File> = repoRoot.walkTopDown()
    .onEnter { it.name !in skippedDirectories }
    .filter { it.isFile && it.extension in extensions }
    .toList()

/** [this] with every character blanked except line breaks, so offsets and line numbers stay. */
internal fun String.blanked(): String =
    map { char -> if (char == NEW_LINE) NEW_LINE else BLANK }.joinToString(String())

internal fun String.lineAt(offset: Int): Int = substring(0, offset).count { it == NEW_LINE } + 1

/** The distinct lines of [offsets] in [this], in order. */
internal fun String.linesAt(offsets: Sequence<Int>): List<Int> =
    offsets.map(::lineAt).distinct().sorted().toList()

/** `path:line` for every line [linesOf] finds in each of [files]; paths from the root, with `/`. */
internal fun violationLines(
    files: List<File>,
    linesOf: (path: String, text: String) -> List<Int>
): List<String> = files.flatMap { file ->
    val path = file.relativeTo(repoRoot).invariantSeparatorsPath
    linesOf(path, file.readText()).map { line -> "$path$LOCATION_SEPARATOR$line" }
}

/** Fails with [message] followed by one violation per line. */
internal fun assertNoViolations(message: String, violations: List<String>) =
    assertTrue(violations.isEmpty(), message + violations.joinToString(VIOLATION_SEPARATOR))
