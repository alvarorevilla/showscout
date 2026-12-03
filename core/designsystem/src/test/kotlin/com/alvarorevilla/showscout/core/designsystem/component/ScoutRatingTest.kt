package com.alvarorevilla.showscout.core.designsystem.component

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Spec A10: one decimal in the user's language, read as "Rating 8.0" rather than a bare number. */
@RunWith(AndroidJUnit4::class)
class ScoutRatingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun render() = composeRule.setContent {
        ScoutTheme(dynamicColor = false) { ScoutRating(RATING) }
    }

    @Test
    fun `GIVEN English WHEN a rating is shown THEN decimal point and a label`() {
        render()
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.scout_rating, ENGLISH)
        ).assertExists()
    }

    @Test
    @Config(qualifiers = SPANISH)
    fun `GIVEN Spanish WHEN a rating is shown THEN decimal comma and a label`() {
        render()
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.scout_rating, SPANISH_VALUE)
        ).assertExists()
    }

    private companion object {
        const val RATING = 8.0
        const val ENGLISH = "8.0"
        const val SPANISH_VALUE = "8,0"
        const val SPANISH = "es"
    }
}
