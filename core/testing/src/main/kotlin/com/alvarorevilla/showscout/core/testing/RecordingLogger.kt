package com.alvarorevilla.showscout.core.testing

import com.alvarorevilla.showscout.core.common.log.Logger

/** Records every warning so tests can assert that a failure was logged with its cause. */
public class RecordingLogger : Logger {
    /** One recorded call to [warn]. */
    public data class Warning(val tag: String, val message: String, val throwable: Throwable?)

    private val recorded = mutableListOf<Warning>()

    /** Warnings in the order they were logged. */
    public val warnings: List<Warning>
        get() = recorded.toList()

    override fun warn(tag: String, message: String, throwable: Throwable?) {
        recorded += Warning(tag, message, throwable)
    }
}
