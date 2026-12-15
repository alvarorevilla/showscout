package com.alvarorevilla.showscout.architecture

import java.io.File
import kotlin.test.assertTrue
import org.junit.Test

private const val README = "README.md"
private const val SCREENSHOTS_PAGE = "docs/screenshots.md"
private const val FRAGMENT = '#'
private const val BROKEN_LINKS = "Links to missing files: "
private const val MISSING_SCREENSHOTS = "The screenshots page does not show these references: "
private const val SCREENSHOTS_NOT_LINKED = "README does not link the screenshots page: "
private const val REFERENCES_DIR = "src/test/screenshots/"
private const val SEARCH_HIGHLY_RATED = "search_highly_rated"
private const val SEARCH_SUCCESS = "search_success"
private const val DETAIL_FULL = "detail_full"
private const val SEARCH_ERROR = "search_error"
private const val LIGHT = "_light.png"
private const val DARK = "_dark.png"

/** A scheme (`https:`, `mailto:`): an external link, not a file. */
private const val SCHEME_PATTERN = "^[a-z]+:"
private val externalLink = Regex(SCHEME_PATTERN, RegexOption.IGNORE_CASE)

/**
 * `[text](target)` and `![alt](target)` (the target ends at the first space or `)`), and the
 * `src` of an HTML `<img>`, which the README uses to size the demo GIF.
 */
private const val LINK_PATTERN = """\]\(([^)\s]+)|<img[^>]*\ssrc="([^"]+)""""
private val markdownLink = Regex(LINK_PATTERN)
private const val ARROW = " → "
private const val TEMP_PREFIX = "doc"
private const val TEMP_SUFFIX = ".md"
private const val HTML_IMAGE_SOURCE = "docs/images/demo.gif"
private const val HTML_IMAGE = "<p><img src=\"" + HTML_IMAGE_SOURCE + "\" width=\"300\"></p>"
private const val HTML_IMAGE_NOT_READ = "An <img src> was not read as a link: "

/** The screens the screenshots page must show, each in light and dark. */
private val shownScreens = listOf(SEARCH_HIGHLY_RATED, SEARCH_SUCCESS, DETAIL_FULL, SEARCH_ERROR)
private val themes = listOf(LIGHT, DARK)

/**
 * The README and the docs never point to a file that does not exist, and the UI the screenshot
 * tests verify is one link away from the README: the screenshots page shows their reference images.
 */
class DocsLinksTest {

    @Test
    fun `GIVEN the README and the docs WHEN their links are resolved THEN every target exists`() {
        // Given
        val documents = sourceFiles(MARKDOWN_EXTENSION)
        assertTrue(documents.isNotEmpty())

        // When
        val broken = documents.flatMap { document ->
            relativeLinks(document).filterNot { File(document.parentFile, it).exists() }
                .map { document.relativeTo(repoRoot).path + ARROW + it }
        }

        // Then
        assertTrue(broken.isEmpty(), BROKEN_LINKS + broken)
    }

    @Test
    fun `GIVEN the screenshots page WHEN read THEN search, detail, error, light and dark`() {
        // Given
        val links = relativeLinks(File(repoRoot, SCREENSHOTS_PAGE))

        // When
        val missing = shownScreens.flatMap { screen -> themes.map { screen + it } }
            .filterNot { image -> links.any { it.endsWith(REFERENCES_DIR + image) } }

        // Then
        assertTrue(missing.isEmpty(), MISSING_SCREENSHOTS + missing)
    }

    @Test
    fun `GIVEN the README WHEN its links are read THEN the screenshots page is one`() {
        // Given
        val readme = File(repoRoot, README)

        // When
        val links = relativeLinks(readme)

        // Then
        assertTrue(SCREENSHOTS_PAGE in links, SCREENSHOTS_NOT_LINKED + links)
    }

    @Test
    fun `GIVEN an HTML image in a document WHEN its links are read THEN its source is one`() {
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
    private fun relativeLinks(document: File): List<String> =
        markdownLink.findAll(document.readText())
            .map { match -> match.groupValues.drop(1).first(String::isNotEmpty) }
            .map { it.substringBefore(FRAGMENT) }
            .filter { it.isNotEmpty() && !externalLink.containsMatchIn(it) }
            .toList()
}
