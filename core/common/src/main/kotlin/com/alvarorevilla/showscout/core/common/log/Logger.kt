package com.alvarorevilla.showscout.core.common.log

/**
 * Diagnostic logging of failures the app recovers from: a network call that `safeCall` maps to a
 * `DataError` (with the original exception) and a preference that cannot be read or written
 * (decision "Preference errors"). Implementations decide whether anything is written: Logcat in
 * debug builds, nothing in release.
 */
interface Logger {
    fun warn(tag: String, message: String, throwable: Throwable? = null)
}
