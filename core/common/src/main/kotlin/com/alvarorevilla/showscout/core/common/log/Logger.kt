package com.alvarorevilla.showscout.core.common.log

/** Failures the app recovers from and the user cannot fix: Logcat in debug, none in release. */
interface Logger {
    fun warn(tag: String, message: String, throwable: Throwable? = null)
}
