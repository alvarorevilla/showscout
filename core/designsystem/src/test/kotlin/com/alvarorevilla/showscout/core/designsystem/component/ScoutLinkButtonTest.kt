package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.testing.FailingUriHandler
import com.alvarorevilla.showscout.core.designsystem.testing.RecordingUriHandler
import com.alvarorevilla.showscout.core.designsystem.testing.assertTouchTargetIsAtLeast
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A link opens its URL, and a device with no app for it reports the failure, never crashes. */
@RunWith(AndroidJUnit4::class)
class ScoutLinkButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val recording = RecordingUriHandler()
    private var failures = 0

    private fun render(uriHandler: UriHandler) = composeRule.setContent {
        CompositionLocalProvider(LocalUriHandler provides uriHandler) {
            ScoutTheme {
                ScoutLinkButton(text = LABEL, url = URL, onLinkError = { failures++ })
            }
        }
    }

    @Test
    fun `GIVEN a link WHEN tapped THEN its URL opens`() {
        // Given
        render(recording)

        // When
        composeRule.onNodeWithText(LABEL).performClick()

        // Then
        assertEquals(listOf(URL), recording.opened)
        assertEquals(0, failures)
    }

    @Test
    fun `GIVEN no app for the link WHEN tapped THEN the failure is reported, no crash`() {
        // Given
        render(FailingUriHandler)

        // When
        composeRule.onNodeWithText(LABEL).performClick()

        // Then
        assertEquals(1, failures)
    }

    @Test
    fun `GIVEN a link WHEN read by TalkBack THEN a link to its URL, not a button`() {
        // When
        render(recording)

        // Then: the text carries the URL as a link (an accessibility service reads it as a link)
        val node = composeRule.onNodeWithText(LABEL).fetchSemanticsNode()
        val text = node.config[SemanticsProperties.Text].single()
        val links = text.getLinkAnnotations(0, text.length).map { it.item }
        assertEquals(listOf(URL), links.filterIsInstance<LinkAnnotation.Url>().map { it.url })
        assertNotEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role))
    }

    @Test
    fun `GIVEN a link WHEN measured THEN its touch target is at least 48 dp`() {
        // When
        render(recording)

        // Then
        composeRule.onNodeWithText(LABEL).assertTouchTargetIsAtLeast(composeRule.density)
    }

    private companion object {
        const val LABEL = "IMDb"
        const val URL = "https://www.imdb.com/title/tt9813792/"
    }
}
