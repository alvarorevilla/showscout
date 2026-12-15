package com.alvarorevilla.showscout.core.common.log

/**
 * Diagnostic logging of failures the app recovers from: a network call that `safeCall` maps to a
 * `DataError` (with the original exception), invalid TVMaze items dropped from a list, a network
 * callback the system refuses to register, and a preference that cannot be read or written (the
 * user cannot fix any of them). Implementations decide whether anything is written: Logcat in
 * debug builds, nothing in release.
 */
public interface Logger {
    /** Logs a recovered failure under [tag]; [throwable] is its original cause, if any. */
    public fun warn(tag: String, message: String, throwable: Throwable? = null)
}
