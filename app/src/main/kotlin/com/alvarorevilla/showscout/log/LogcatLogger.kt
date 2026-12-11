package com.alvarorevilla.showscout.log

import android.util.Log
import com.alvarorevilla.showscout.core.common.log.Logger

/**
 * Debug builds: warnings go to Logcat with their original exception, to diagnose `Unknown` errors.
 */
internal class LogcatLogger : Logger {
    override fun warn(tag: String, message: String, throwable: Throwable?) {
        Log.w(tag, message, throwable)
    }
}
