package com.alvarorevilla.showscout.feature.settings.data.source

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.alvarorevilla.showscout.core.testing.RecordingLogger
import com.alvarorevilla.showscout.feature.settings.data.di.settingsCorruptionHandler
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import java.io.File
import java.io.IOException
import kotlin.test.assertEquals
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

/**
 * No stored theme means "follow the system"; a stored one survives a new instance, and the file an
 * earlier version wrote (one boolean) keeps its meaning both ways.
 */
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
    fun `GIVEN nothing stored WHEN read THEN System, follow the system`() = runTest {
        // When
        val mode = source().themeMode.first()

        // Then
        assertEquals(ThemeMode.System, mode)
    }

    @Test
    fun `GIVEN Dark stored WHEN read again THEN Dark`() = runTest {
        // Given
        val source = source()
        source.setThemeMode(ThemeMode.Dark)

        // When
        val mode = source.themeMode.first()

        // Then
        assertEquals(ThemeMode.Dark, mode)
    }

    @Test
    fun `GIVEN Light stored WHEN a new instance reads the same file THEN Light`() = runTest {
        // Given: the first instance's scope ends, as when the app is closed
        val firstScope = CoroutineScope(coroutineContext + Job())
        source(firstScope).setThemeMode(ThemeMode.Light)
        firstScope.coroutineContext[Job]?.cancel()

        // When
        val mode = source().themeMode.first()

        // Then
        assertEquals(ThemeMode.Light, mode)
    }

    @Test
    fun `GIVEN the boolean an earlier version stored WHEN read THEN true is Dark, false Light`() =
        runTest {
            // When: a file written before the theme had three modes
            val modes = listOf(true, false).map { dark ->
                writeRaw(dark)
                val scope = CoroutineScope(coroutineContext + Job())
                source(scope).themeMode.first().also { scope.coroutineContext[Job]?.cancel() }
            }

            // Then: an update keeps the user's choice
            assertEquals(listOf(ThemeMode.Dark, ThemeMode.Light), modes)
        }

    @Test
    fun `GIVEN each mode WHEN stored THEN the same key and value an earlier version reads`() =
        runTest {
            // When
            val stored = listOf(ThemeMode.Dark, ThemeMode.Light, ThemeMode.System).map { mode ->
                val scope = CoroutineScope(coroutineContext + Job())
                source(scope).setThemeMode(mode)
                scope.coroutineContext[Job]?.cancel()
                readRaw()
            }

            // Then: System removes the key, so a downgrade follows the system too
            assertEquals(listOf(true, false, null), stored)
        }

    @Test
    fun `GIVEN a corrupt file WHEN read, then Dark stored THEN System, then Dark, nothing logged`() =
        runTest {
            // Given
            file.writeText(GARBAGE)
            val source = source()

            // When
            val mode = source.themeMode.first()
            source.setThemeMode(ThemeMode.Dark)
            val stored = source.themeMode.first()

            // Then: the handler replaced the file; without it every read and write would fail
            // and be logged, and Dark would never be read back
            assertEquals(listOf(ThemeMode.System, ThemeMode.Dark), listOf(mode, stored))
            assertEquals(emptyList(), logger.warnings)
        }

    @Test
    fun `GIVEN an unreadable disk WHEN read THEN System, follow the system, and a log entry`() =
        runTest {
            // When
            val mode = DataStoreThemeSource(brokenDisk, logger).themeMode.first()

            // Then
            assertEquals(ThemeMode.System, mode)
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
            DataStoreThemeSource(brokenDisk, logger).setThemeMode(ThemeMode.Dark)

            // Then
            val warning = logger.warnings.single()
            assertEquals(
                listOf(TAG, WRITE_FAILED, DISK_FAILURE),
                listOf(warning.tag, warning.message, warning.throwable?.message)
            )
        }

    /** Writes [dark] under the key as an earlier version did, through a store that then closes. */
    private suspend fun TestScope.writeRaw(dark: Boolean) = withRawStore { store ->
        store.edit { preferences -> preferences[rawKey] = dark }
    }

    /** The boolean under the key, read as an earlier version would, through a store that closes. */
    private suspend fun TestScope.readRaw(): Boolean? =
        withRawStore { store -> store.data.first()[rawKey] }

    /** One DataStore per file may be active: this one closes before the source opens the file. */
    private suspend fun <R> TestScope.withRawStore(
        block: suspend (DataStore<Preferences>) -> R
    ): R {
        val scope = CoroutineScope(coroutineContext + Job())
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        return block(store).also { scope.coroutineContext[Job]?.cancel() }
    }

    private companion object {
        const val DISK_FAILURE = "disk failure"
        const val TAG = "DataStoreThemeSource"
        const val READ_FAILED = "Theme preference unreadable; following the system"
        const val WRITE_FAILED = "Theme preference not stored; kept for this session"
        const val GARBAGE = "not a preferences file"
        const val FILE_NAME = "settings.preferences_pb"
        const val DARK_THEME_KEY = "dark_theme"
        val rawKey = booleanPreferencesKey(DARK_THEME_KEY)
    }
}
