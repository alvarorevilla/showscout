package com.alvarorevilla.showscout.architecture

import java.io.File

/** Set by `architecture-tests/build.gradle.kts`: the repository root, for rules that walk files. */
private const val ROOT_DIR_PROPERTY = "showscout.rootDir"

/** Kotlin sources and Gradle scripts, as `File.extension` gives them. */
internal const val KOTLIN_EXTENSION = "kt"
internal const val SCRIPT_EXTENSION = "kts"
internal const val MARKDOWN_EXTENSION = "md"

/** Generated or tool folders: not our code. */
private const val BUILD_DIR = "build"
private const val GRADLE_DIR = ".gradle"
private const val KOTLIN_DIR = ".kotlin"
private const val GIT_DIR = ".git"
private const val IDEA_DIR = ".idea"

/** Claude Code creates agent worktrees here: other branches' code. */
private const val CLAUDE_DIR = ".claude"
private val skippedDirectories =
    setOf(BUILD_DIR, GRADLE_DIR, KOTLIN_DIR, GIT_DIR, IDEA_DIR, CLAUDE_DIR)

private const val NEW_LINE = '\n'
private const val BLANK = ' '

/** The repository root. */
internal val repoRoot: File
    get() = File(checkNotNull(System.getProperty(ROOT_DIR_PROPERTY)))

/**
 * Every file of the repository with one of [extensions], skipping build output, tool state and
 * agent worktrees. One walk for every rule that reads files, so they all skip the same folders.
 */
internal fun sourceFiles(vararg extensions: String): List<File> = repoRoot.walkTopDown()
    .onEnter { it.name !in skippedDirectories }
    .filter { it.isFile && it.extension in extensions }
    .toList()

/** [this] with every character blanked except line breaks, so offsets and line numbers stay. */
internal fun String.blanked(): String =
    map { char -> if (char == NEW_LINE) NEW_LINE else BLANK }.joinToString(String())

/** The 1-based line of [offset] in [this]. */
internal fun String.lineAt(offset: Int): Int = substring(0, offset).count { it == NEW_LINE } + 1
