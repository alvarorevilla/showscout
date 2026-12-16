package com.alvarorevilla.showscout.log

import com.alvarorevilla.showscout.core.common.log.Logger

internal object NoOpLogger : Logger {
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
}
