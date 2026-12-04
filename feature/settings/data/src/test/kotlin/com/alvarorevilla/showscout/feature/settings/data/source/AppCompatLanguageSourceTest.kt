package com.alvarorevilla.showscout.feature.settings.data.source

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

/**
 * Review finding: the language must follow changes made outside the switch (system settings, the
 * phone's language), or the flag shows the old one and its first tap does nothing.
 */
@RunWith(AndroidJUnit4::class)
class AppCompatLanguageSourceTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `GIVEN an English phone WHEN read THEN English`() = runTest {
        assertEquals(AppLanguage.English, AppCompatLanguageSource(app).language.first())
    }

    @Test
    fun `GIVEN the app following the phone WHEN the phone switches to Spanish THEN Spanish`() =
        runTest {
            // Given
            val source = AppCompatLanguageSource(app)
            val seen = mutableListOf<AppLanguage>()
            backgroundScope.launch { source.language.take(2).toList(seen) }
            runCurrent()

            // When
            RuntimeEnvironment.setQualifiers(SPANISH)
            app.onConfigurationChanged(app.resources.configuration)
            runCurrent()

            // Then
            assertEquals(listOf(AppLanguage.English, AppLanguage.Spanish), seen)
        }

    private companion object {
        const val SPANISH = "es"
    }
}
