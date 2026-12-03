package com.alvarorevilla.showscout.core.common.log

/**
 * Diagnostic logging. Keeps the original exception when `safeCall` maps it to a `DataError`.
 * Implementations decide whether anything is written: Logcat in debug builds, nothing in release.
 */
interface Logger {
    fun warn(tag: String, message: String, throwable: Throwable? = null)
}
