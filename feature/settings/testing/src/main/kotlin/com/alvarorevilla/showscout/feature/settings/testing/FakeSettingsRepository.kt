package com.alvarorevilla.showscout.feature.settings.testing

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory [SettingsRepository] that writes like DataStore: one write at a time, in the order they
 * were asked, each taking [writeDelayMs] of virtual time. Unlike DataStore's conflated reads, it
 * emits every stored value, so tests see each one reach the screen.
 */
public class FakeSettingsRepository(initial: AppSettings = AppSettings(ThemeMode.System)) :
    SettingsRepository {
    private val values = MutableSharedFlow<AppSettings>(replay = 1).apply { tryEmit(initial) }
    private val writes = Mutex()

    override val settings: Flow<AppSettings> = values.onStart { delay(readDelayMs) }

    /**
     * Virtual time every collection waits before its first value, like DataStore reading its file
     * (splash tests).
     */
    public var readDelayMs: Long = 0

    /** What is stored now: the last write that succeeded. */
    public var stored: AppSettings = initial
        private set

    /** Virtual time each write takes, like DataStore's disk write (optimistic UI tests). */
    public var writeDelayMs: Long = 0

    /** Writes return without storing anything, as when the disk fails and the source logs it. */
    public var writesFail: Boolean = false

    override suspend fun setThemeMode(mode: ThemeMode): Unit = writes.withLock {
        delay(writeDelayMs)
        if (writesFail) return@withLock
        stored = stored.copy(themeMode = mode)
        values.emit(stored)
    }
}
