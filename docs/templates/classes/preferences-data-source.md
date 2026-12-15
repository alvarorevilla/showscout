# Class — preferences data source

`:feature:<name>:data` · pkg `data.source` · `internal`, reads and writes one small user preference with Preferences
DataStore

## Purpose
Stores a user choice that must survive restarts (the theme: `DataStoreThemeSource`) and exposes it as a `Flow`, so
every reader updates when it changes, as a domain value (`ThemeMode`): `System` means "not chosen yet", and the app
follows the system theme.

## Why it is designed this way
- **Preferences DataStore**, as Google and Now in Android recommend: asynchronous, transactional, `Flow`-based.
  *Rejected:* `SharedPreferences` (synchronous disk reads on the main thread, no `Flow`).
- **One process-wide DataStore per file, through the `preferencesDataStore` delegate on `Context`.** DataStore forbids
  two active instances on the same file; a Hilt `@Singleton` is per graph, and the E2E tests build a new graph per
  test, so a second instance would hang the app at start. *Rejected:* creating it in a `@Provides` function.
- **Never fails the app.** A corrupt file is replaced (`ReplaceFileCorruptionHandler`) and an unreadable one reads as
  "nothing stored" (`catch` on `IOException`), so the splash, which waits for the first value, can never hang. A
  failed write keeps the choice for the session only. Both are logged through `Logger`, not returned
  (decision "Preference errors"). *Rejected:* letting `IOException` reach the ViewModel.
- **Keeps the format already on users' devices.** The three `ThemeMode`s map one to one onto the boolean key: absent is
  `System`, `true` `Dark`, `false` `Light`; writing `System` removes the key. An update keeps the user's choice with
  no migration, and a downgrade still reads it. *Rejected:* a new string key with a migration (a second key to keep in
  sync and a one-off code path, for no new state). Deciding what `System` shows is the domain's job
  (`ThemeMode.isDark`).

## Rules
- `internal`, in `data.source`, wrapped by the feature's repository; the domain never sees DataStore types.
- Keys are named constants; one source per preference group.
- Tests build their own DataStore on a temporary file with the test's scope and the same corruption handler, and
  prove the stored format both ways (a file written by an earlier version reads as the same mode; each mode writes
  what an earlier version reads).

## Template
```kotlin
private const val DARK_THEME_KEY = "dark_theme"
private const val TAG = "DataStoreThemeSource"
private const val READ_FAILED = "Theme preference unreadable; following the system"
private const val WRITE_FAILED = "Theme preference not stored; kept for this session"

/**
 * The stored theme mode in Preferences DataStore, under its boolean key, the format already on
 * users' devices: absent is [ThemeMode.System], `true` [ThemeMode.Dark], `false`
 * [ThemeMode.Light]. The three modes map one to one onto it, so an update keeps the user's choice
 * with no migration and a downgrade still reads what this version wrote. *Rejected:* a new string
 * key with a migration, which adds a second key to keep in sync and a one-off code path for no new
 * state.
 */
internal class DataStoreThemeSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val logger: Logger
) {

    private val key = booleanPreferencesKey(DARK_THEME_KEY)

    /**
     * An unreadable file means "nothing stored": the app follows the system instead of failing.
     * Logged, not returned: the user cannot fix it.
     */
    val themeMode: Flow<ThemeMode> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            logger.warn(TAG, READ_FAILED, error)
            emit(emptyPreferences())
        }
        .map { preferences -> preferences[key].toThemeMode() }

    /**
     * System removes the key, as before any choice. A failed write keeps the theme for this
     * session only; logged, for the same reason.
     */
    suspend fun setThemeMode(mode: ThemeMode) {
        try {
            dataStore.edit { preferences ->
                when (mode) {
                    ThemeMode.System -> preferences.remove(key)
                    ThemeMode.Light -> preferences[key] = false
                    ThemeMode.Dark -> preferences[key] = true
                }
            }
        } catch (error: IOException) {
            logger.warn(TAG, WRITE_FAILED, error)
        }
    }
}

private fun Boolean?.toThemeMode(): ThemeMode = when (this) {
    null -> ThemeMode.System
    true -> ThemeMode.Dark
    false -> ThemeMode.Light
}
```

```kotlin
private const val SETTINGS_FILE = "settings"

/**
 * Bindings of the settings data layer. Implementations stay `internal`; `:app` only includes this
 * module.
 */
@Module
@InstallIn(SingletonComponent::class)
internal interface SettingsDataModule {

    /**
     * Stateless (the DataStore below is process-wide by itself), so not scoped: a singleton would
     * keep an object alive for nothing.
     */
    @Binds
    fun bindRepository(impl: SettingsRepositoryImpl): SettingsRepository

    companion object {
        @Provides
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            context.settingsPreferences
    }
}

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
