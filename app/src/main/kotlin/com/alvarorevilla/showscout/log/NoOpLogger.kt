package com.alvarorevilla.showscout.log

import com.alvarorevilla.showscout.core.common.log.Logger

/** Release builds: nothing is written, so user queries never end up in device logs. */
internal object NoOpLogger : Logger {
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
}
