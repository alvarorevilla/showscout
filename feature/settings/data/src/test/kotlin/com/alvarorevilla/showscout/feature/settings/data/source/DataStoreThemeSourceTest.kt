package com.alvarorevilla.showscout.feature.settings.data.source

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.alvarorevilla.showscout.feature.settings.data.di.settingsCorruptionHandler
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Spec A3: no stored theme means "follow the system"; a stored one survives a new instance. */
class DataStoreThemeSourceTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, FILE_NAME) }

    private fun TestScope.source(scope: CoroutineScope = backgroundScope) = DataStoreThemeSource(
        PreferenceDataStoreFactory.create(
            corruptionHandler = settingsCorruptionHandler(),
            scope = scope,
            produceFile = { file }
        )
    )

    @Test
    fun `GIVEN nothing stored WHEN read THEN null, follow the system`() = runTest {
        assertNull(source().darkTheme.first())
    }

    @Test
    fun `GIVEN dark stored WHEN read again THEN dark`() = runTest {
        // Given
        val source = source()

        // When
        source.setDarkTheme(true)

        // Then
        assertEquals(true, source.darkTheme.first())
    }

    @Test
    fun `GIVEN light stored WHEN a new instance reads the same file THEN light`() = runTest {
        // Given: the first instance's scope ends, as when the app is closed
        val firstScope = CoroutineScope(coroutineContext + Job())
        source(firstScope).setDarkTheme(false)
        firstScope.coroutineContext[Job]?.cancel()

        // When
        val darkTheme = source().darkTheme.first()

        // Then
        assertEquals(false, darkTheme)
    }

    @Test
    fun `GIVEN a corrupt file WHEN read THEN null, follow the system, no crash`() = runTest {
        // Given
        file.writeText(GARBAGE)

        // When / Then
        assertNull(source().darkTheme.first())
    }

    private companion object {
        const val GARBAGE = "not a preferences file"
        const val FILE_NAME = "settings.preferences_pb"
    }
}
