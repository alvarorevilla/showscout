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
// :core:common
/**
 * Diagnostic logging of failures the app recovers from: a network call that `safeCall` maps to a
 * `DataError` (with the original exception) and a preference that cannot be read or written
 * (decision "Preference errors"). Implementations decide whether anything is written: Logcat in
 * debug builds, nothing in release.
 */
interface Logger {
    fun warn(tag: String, message: String, throwable: Throwable? = null)
}

// :app · log
/** Debug builds: warnings go to Logcat with their original exception, to diagnose `Unknown` errors. */
internal class LogcatLogger : Logger {
    override fun warn(tag: String, message: String, throwable: Throwable?) {
        Log.w(tag, message, throwable)
    }
}

/** Release builds: nothing is written, so user queries never end up in device logs. */
internal object NoOpLogger : Logger {
    override fun warn(tag: String, message: String, throwable: Throwable?) = Unit
}

/** Binds the port in `:app`, the only module that knows the build type. Stateless, so not scoped. */
@Module
@InstallIn(SingletonComponent::class)
internal object LoggerModule {
    @Provides
    fun provideLogger(): Logger = loggerFor(isDebug = BuildConfig.DEBUG)
}

/** Logcat in debug builds; nothing in release, so no user query reaches a release log. */
internal fun loggerFor(isDebug: Boolean): Logger = if (isDebug) LogcatLogger() else NoOpLogger

// :core:testing
/** Records every warning so tests can assert that a failure was logged with its cause. */
class RecordingLogger : Logger {
    /** One recorded call to [warn]. */
    data class Warning(val tag: String, val message: String, val throwable: Throwable?)

    private val recorded = mutableListOf<Warning>()

    /** Warnings in the order they were logged. */
    val warnings: List<Warning>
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
