package com.alvarorevilla.showscout.feature.settings.testing

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory [SettingsRepository] that writes like DataStore: one write at a time, in the order they
 * were asked, each taking [writeDelayMs] of virtual time and emitting its value (never merged with
 * the next one, so tests see every stored value reach the screen).
 */
class FakeSettingsRepository(initial: AppSettings = AppSettings(darkTheme = null)) :
    SettingsRepository {
    private val values = MutableSharedFlow<AppSettings>(replay = 1).apply { tryEmit(initial) }
    private val writes = Mutex()

    override val settings: Flow<AppSettings> = values

    /** What is stored now: the last write that succeeded. */
    var stored: AppSettings = initial
        private set

    /** Virtual time each write takes, like DataStore's disk write (optimistic UI tests). */
    var writeDelayMs: Long = 0

    /** Writes return without storing anything, as when the disk fails and the source logs it. */
    var failWrites: Boolean = false

    override suspend fun setDarkTheme(dark: Boolean) = writes.withLock {
        delay(writeDelayMs)
        if (failWrites) return@withLock
        stored = stored.copy(darkTheme = dark)
        values.emit(stored)
    }
}
