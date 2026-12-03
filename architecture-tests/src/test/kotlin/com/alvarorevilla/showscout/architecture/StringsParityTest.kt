package com.alvarorevilla.showscout.architecture

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.w3c.dom.Element

private const val ROOT_DIR_PROPERTY = "showscout.rootDir"
private const val DEFAULT_STRINGS = "src/main/res/values/strings.xml"
private const val SPANISH_STRINGS = "src/main/res/values-es/strings.xml"
private const val BUILD_DIR = "build"
private const val STRING_TAG = "string"
private const val PLURALS_TAG = "plurals"
private const val NAME_ATTRIBUTE = "name"
private const val TRANSLATABLE_ATTRIBUTE = "translatable"
private const val FALSE = "false"
private const val MISSING_TRANSLATION = "Spanish strings differ from English in "

/**
 * Spec R7/A9 (i18n rule): every translatable string and plural exists in English (`values`) and
 * Spanish (`values-es`). A missing translation would silently show English to Spanish users.
 */
class StringsParityTest {

    private val root = File(checkNotNull(System.getProperty(ROOT_DIR_PROPERTY)))

    @Test
    fun `GIVEN every module WHEN comparing English and Spanish strings THEN they declare the same names`() {
        // Given
        val modules = root.walkTopDown()
            .onEnter { it.name != BUILD_DIR }
            .filter { File(it, DEFAULT_STRINGS).isFile }
            .toList()
        assertTrue(modules.isNotEmpty())

        // Then
        modules.forEach { module ->
            val english = translatableNames(File(module, DEFAULT_STRINGS))
            val spanish = File(module, SPANISH_STRINGS).takeIf {
                it.isFile
            }?.let(::translatableNames).orEmpty()
            assertEquals(english, spanish, MISSING_TRANSLATION + module.relativeTo(root))
        }
    }

    private fun translatableNames(file: File): Set<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        return listOf(STRING_TAG, PLURALS_TAG).flatMap { tag ->
            val nodes = document.getElementsByTagName(tag)
            (0 until nodes.length).map { nodes.item(it) as Element }
        }
            .filterNot { it.getAttribute(TRANSLATABLE_ATTRIBUTE) == FALSE }
            .map { it.getAttribute(NAME_ATTRIBUTE) }
            .toSet()
    }
}
