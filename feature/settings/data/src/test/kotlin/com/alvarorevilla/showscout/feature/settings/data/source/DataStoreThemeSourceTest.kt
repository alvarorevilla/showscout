package com.alvarorevilla.showscout.feature.settings.data.source

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.alvarorevilla.showscout.core.testing.RecordingLogger
import com.alvarorevilla.showscout.feature.settings.data.di.settingsCorruptionHandler
import java.io.File
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** No stored theme means "follow the system"; a stored one survives a new instance. */
class DataStoreThemeSourceTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, FILE_NAME) }
    private val logger = RecordingLogger()

    /** A disk that fails every read and write. */
    private val brokenDisk = object : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException(DISK_FAILURE) }

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences
        ): Preferences = throw IOException(DISK_FAILURE)
    }

    private fun TestScope.source(scope: CoroutineScope = backgroundScope) = DataStoreThemeSource(
        logger = logger,
        dataStore = PreferenceDataStoreFactory.create(
            corruptionHandler = settingsCorruptionHandler(),
            scope = scope,
            produceFile = { file }
        )
    )

    @Test
    fun `GIVEN nothing stored WHEN read THEN null, follow the system`() = runTest {
        // When
        val darkTheme = source().darkTheme.first()

        // Then
        assertNull(darkTheme)
    }

    @Test
    fun `GIVEN dark stored WHEN read again THEN dark`() = runTest {
        // Given
        val source = source()
        source.setDarkTheme(true)

        // When
        val darkTheme = source.darkTheme.first()

        // Then
        assertTrue(assertNotNull(darkTheme))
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
        assertFalse(assertNotNull(darkTheme))
    }

    @Test
    fun `GIVEN a corrupt file WHEN read THEN null, follow the system, no crash`() = runTest {
        // Given
        file.writeText(GARBAGE)

        // When
        val darkTheme = source().darkTheme.first()

        // Then
        assertNull(darkTheme)
    }

    @Test
    fun `GIVEN an unreadable disk WHEN read THEN null, follow the system, and a log entry`() =
        runTest {
            // When
            val darkTheme = DataStoreThemeSource(brokenDisk, logger).darkTheme.first()

            // Then
            assertNull(darkTheme)
            val warning = logger.warnings.single()
            assertEquals(
                listOf(TAG, READ_FAILED, DISK_FAILURE),
                listOf(warning.tag, warning.message, warning.throwable?.message)
            )
        }

    @Test
    fun `GIVEN an unwritable disk WHEN the theme is stored THEN no crash, and a log entry`() =
        runTest {
            // When
            DataStoreThemeSource(brokenDisk, logger).setDarkTheme(true)

            // Then
            val warning = logger.warnings.single()
            assertEquals(
                listOf(TAG, WRITE_FAILED, DISK_FAILURE),
                listOf(warning.tag, warning.message, warning.throwable?.message)
            )
        }

    private companion object {
        const val DISK_FAILURE = "disk failure"
        const val TAG = "Settings"
        const val READ_FAILED = "Theme preference unreadable; following the system"
        const val WRITE_FAILED = "Theme preference not stored; kept for this session"
        const val GARBAGE = "not a preferences file"
        const val FILE_NAME = "settings.preferences_pb"
    }
}
