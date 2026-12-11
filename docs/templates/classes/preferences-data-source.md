# Class — preferences data source

`:feature:<name>:data` · pkg `data.source` · `internal`, reads and writes one small user preference with Preferences
DataStore

## Purpose
Stores a user choice that must survive restarts (the theme: `DataStoreThemeSource`) and exposes it as a `Flow`, so
every reader updates when it changes. `null` means "not chosen yet": the app follows its default (the system theme).

## Why it is designed this way
- **Preferences DataStore**, as Google and Now in Android recommend: asynchronous, transactional, `Flow`-based.
  *Rejected:* `SharedPreferences` (synchronous disk reads on the main thread, no `Flow`).
- **One process-wide DataStore per file, through the `preferencesDataStore` delegate on `Context`.** DataStore forbids
  two active instances on the same file; a Hilt `@Singleton` is per graph, and the E2E tests build a new graph per
  test, which hung the app at start (#64). *Rejected:* creating it in a `@Provides` function.
- **Never fails the app.** A corrupt file is replaced (`ReplaceFileCorruptionHandler`) and an unreadable one reads as
  "nothing stored" (`catch` on `IOException`), so the splash, which waits for the first value, can never hang. A
  failed write keeps the choice for the session only. Both are logged through `Logger`, not returned
  (decision "Preference errors"). *Rejected:* letting `IOException` reach the ViewModel.
- **Stores the raw choice, nullable.** Deciding what "not chosen" means (follow the system) is the reader's job.

## Rules
- `internal`, in `data.source`, wrapped by the feature's repository; the domain never sees DataStore types.
- Keys are named constants; one source per preference group.
- Tests build their own DataStore on a temporary file with the test's scope and the same corruption handler.

## Template
```kotlin
private const val DARK_THEME_KEY = "dark_theme"
private const val TAG = "Settings"
private const val READ_FAILED = "Theme preference unreadable; following the system"
private const val WRITE_FAILED = "Theme preference not stored; kept for this session"

/**
 * The stored theme in Preferences DataStore: `null` while nothing is stored (follow the system).
 */
internal class DataStoreThemeSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val logger: Logger
) {

    private val key = booleanPreferencesKey(DARK_THEME_KEY)

    /**
     * An unreadable file means "nothing stored": the app follows the system instead of failing.
     * Logged, not returned: the user cannot fix it (decision "Preference errors").
     */
    val darkTheme: Flow<Boolean?> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            logger.warn(TAG, READ_FAILED, error)
            emit(emptyPreferences())
        }
        .map { preferences -> preferences[key] }

    /** A failed write keeps the theme for this session only; logged, for the same reason. */
    suspend fun setDarkTheme(dark: Boolean) {
        try {
            dataStore.edit { preferences -> preferences[key] = dark }
        } catch (error: IOException) {
            logger.warn(TAG, WRITE_FAILED, error)
        }
    }
}
```

```kotlin
/**
 * Turns a corrupt file into empty preferences (the app follows the system again) instead of failing
 * every read.
 */
internal fun settingsCorruptionHandler() = ReplaceFileCorruptionHandler { emptyPreferences() }

/**
 * One DataStore per file for the whole process, as DataStore requires: a process-wide delegate,
 * not a Hilt singleton, because the E2E tests build a new Hilt graph for each test in one process.
 */
private val Context.settingsPreferences: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_FILE,
    corruptionHandler = settingsCorruptionHandler()
)
```

## How to test it
`DataStoreThemeSourceTest`: nothing stored → `null`; a stored value is read back; a new instance on the same file
reads it (the first one's scope cancelled first); a corrupt file reads as `null`, no crash.

## Common mistakes it prevents
- Two DataStores on one file (`IllegalStateException`, settings never load, splash stuck).
- A corrupt or unreadable file crashing the app at start.
- Blocking reads on the main thread.
