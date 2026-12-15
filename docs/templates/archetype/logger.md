# Archetype — Logger

Interface: `:core:common` · pkg `core.common.log` · implementations bound in `:app` · fake: `:core:testing`

## Purpose
Keeps the original exception when `safeCall` turns it into a `DataError`, so failures can be diagnosed in debug
builds. Release builds log nothing.

## Why it is designed this way
- **`DataError` is for the user, the exception is for the developer.** Mapping to `Unknown` is right for the UI but
  loses what actually failed; the logger records it at the moment of mapping.
- **Interface in `:core:common`.** `BaseDataSource` depends on the abstraction; unit tests use a recording fake and
  never touch `android.util.Log`.
- **Debug only, decided in `:app`.** Only the application knows `BuildConfig.DEBUG`; it binds `LogcatLogger` in
  debug and `NoOpLogger` in release, so nothing about requests (queries) reaches release logs.
- **No logging library.** One method is enough; a dependency is not justified.

## Rules
- Only `BaseDataSource.safeCall` logs data failures; nobody logs and rethrows.
- Never log in release; never log cancellation (it is not a failure).

## Template
```kotlin
// :core:common · Logger.kt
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

// :app · LogcatLogger.kt
/**
 * Debug builds: warnings go to Logcat with their original exception, to diagnose `Unknown` errors.
 */
internal class LogcatLogger : Logger {
    override fun warn(tag: String, message: String, throwable: Throwable?) {
        Log.w(tag, message, throwable)
    }
}

// :app · NoOpLogger.kt
/** Release builds: nothing is written, so user queries never end up in device logs. */
internal object NoOpLogger : Logger {
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
}

// :app · LoggerModule.kt
/**
 * Binds the [Logger] port in `:app`, the only module that knows the build type (Logcat in debug,
 * nothing in release). Stateless, so not scoped.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object LoggerModule {
    @Provides
    fun provideLogger(): Logger = loggerFor(isDebug = BuildConfig.DEBUG)
}

/** Logcat in debug builds; nothing in release, so no user query reaches a release log. */
internal fun loggerFor(isDebug: Boolean): Logger = if (isDebug) LogcatLogger() else NoOpLogger

// :core:testing · RecordingLogger.kt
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
```

## How to test it
`BaseDataSource` tests: GIVEN a block that throws `IOException` THEN the result is `Failure(Network)` AND the
`RecordingLogger` holds that exception; GIVEN a cancelled block THEN nothing is logged. The build-type choice is
`loggerFor(isDebug)`, tested for both values (`LoggerModuleTest`); `AppGraphTest` only checks the binding resolves.

## Common mistakes it prevents
- Debugging an `Unknown` error with no clue of its cause.
- User queries ending up in release logs.
- `android.util.Log` calls breaking JVM unit tests.
