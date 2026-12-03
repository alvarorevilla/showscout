package com.alvarorevilla.showscout.log

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowLog

/** Spec A8: a warning reaches Logcat with its tag, message and original exception. */
@RunWith(AndroidJUnit4::class)
class LogcatLoggerTest {

    @Test
    fun `GIVEN a warning with a cause WHEN logging THEN Logcat receives it at warn level`() {
        // Given
        val cause = IllegalStateException(CAUSE)

        // When
        LogcatLogger().warn(TAG, MESSAGE, cause)

        // Then
        val entry = ShadowLog.getLogsForTag(TAG).single()
        assertEquals(Log.WARN, entry.type)
        assertEquals(MESSAGE, entry.msg)
        assertSame(cause, entry.throwable)
    }

    private companion object {
        const val TAG = "Tag"
        const val MESSAGE = "Remote call failed"
        const val CAUSE = "boom"
    }
}
