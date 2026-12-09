package com.alvarorevilla.showscout.architecture

import java.io.File
import kotlin.test.assertTrue
import org.junit.Test

private const val ROOT_DIR_PROPERTY = "showscout.rootDir"
private const val README = "README.md"
private const val MARKDOWN_EXTENSION = "md"
private const val FRAGMENT = '#'
private const val BROKEN_LINKS = "Links to missing files: "
private const val MISSING_SCREENSHOTS = "README does not show these screenshot-test references: "
private const val REFERENCES_DIR = "src/test/screenshots/"
private const val BUILD_DIR = "build"
private const val GRADLE_DIR = ".gradle"
private const val KOTLIN_DIR = ".kotlin"
private const val GIT_DIR = ".git"
private const val IDEA_DIR = ".idea"
private const val CLAUDE_DIR = ".claude"
private const val SEARCH_TOP_RATED = "search_top_rated"
private const val SEARCH_SUCCESS = "search_success"
private const val DETAIL_FULL = "detail_full"
private const val SEARCH_ERROR = "search_error"
private const val LIGHT = "_light.png"
private const val DARK = "_dark.png"

/** A scheme (`https:`, `mailto:`): an external link, not a file. */
private const val SCHEME_PATTERN = "^[a-z]+:"
private val EXTERNAL = Regex(SCHEME_PATTERN, RegexOption.IGNORE_CASE)

/**
 * `[text](target)` and `![alt](target)` (the target ends at the first space or `)`), and the
 * `src` of an HTML `<img>`, which the README uses to size the demo GIF.
 */
private const val LINK_PATTERN = """\]\(([^)\s]+)|<img[^>]*\ssrc="([^"]+)""""
private val LINK = Regex(LINK_PATTERN)
private const val ARROW = " → "
private const val TEMP_PREFIX = "doc"
private const val TEMP_SUFFIX = ".md"
private const val HTML_IMAGE_SOURCE = "docs/images/demo.gif"
private const val HTML_IMAGE = "<p><img src=\"" + HTML_IMAGE_SOURCE + "\" width=\"300\"></p>"
private const val HTML_IMAGE_NOT_READ = "An <img src> was not read as a link: "

/** Folders that are not part of the docs: build output, tool state, agent worktrees. */
private val SKIPPED_DIRS = setOf(BUILD_DIR, GRADLE_DIR, KOTLIN_DIR, GIT_DIR, IDEA_DIR, CLAUDE_DIR)

/** The screens the README must show, each in light and dark (spec #16, R3). */
private val README_SCREENS = listOf(SEARCH_TOP_RATED, SEARCH_SUCCESS, DETAIL_FULL, SEARCH_ERROR)
private val THEMES = listOf(LIGHT, DARK)

/**
 * Spec #16 (R3, R4): the README and the docs never point to a file that does not exist, and the
 * README shows the UI the screenshot tests verify, by linking their reference images.
 */
class DocsLinksTest {

    private val root = File(checkNotNull(System.getProperty(ROOT_DIR_PROPERTY)))

    @Test
    fun `GIVEN the README and the docs WHEN their links are resolved THEN every target exists`() {
        // Given
        val documents = root.walkTopDown()
            .onEnter { it.name !in SKIPPED_DIRS }
            .filter { it.isFile && it.extension == MARKDOWN_EXTENSION }
            .toList()
        assertTrue(documents.isNotEmpty())

        // When
        val broken = documents.flatMap { document ->
            relativeLinks(document).filterNot { File(document.parentFile, it).exists() }
                .map { document.relativeTo(root).path + ARROW + it }
        }

        // Then
        assertTrue(broken.isEmpty(), BROKEN_LINKS + broken)
    }

    @Test
    fun `GIVEN the README WHEN its images are read THEN search, detail and error show in light and dark`() {
        // Given
        val links = relativeLinks(File(root, README))

        // When
        val missing = README_SCREENS.flatMap { screen -> THEMES.map { screen + it } }
            .filterNot { image -> links.any { it.endsWith(REFERENCES_DIR + image) } }

        // Then
        assertTrue(missing.isEmpty(), MISSING_SCREENSHOTS + missing)
    }

    @Test
    fun `GIVEN an HTML image in a document WHEN its links are read THEN its source is one of them`() {
        // Given
        val document = File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX).apply {
            deleteOnExit()
            writeText(HTML_IMAGE)
        }

        // When
        val links = relativeLinks(document)

        // Then
        assertTrue(HTML_IMAGE_SOURCE in links, HTML_IMAGE_NOT_READ + links)
    }

    /** Relative targets only (no URLs, no in-page anchors), without their `#fragment`. */
    private fun relativeLinks(document: File): List<String> = LINK.findAll(document.readText())
        .map { match -> match.groupValues.drop(1).first(String::isNotEmpty) }
        .map { it.substringBefore(FRAGMENT) }
        .filter { it.isNotEmpty() && !EXTERNAL.containsMatchIn(it) }
        .toList()
}
