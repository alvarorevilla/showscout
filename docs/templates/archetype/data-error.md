# Archetype — DataError

`:core:architecture:domain` · pkg `core.architecture.domain.error`

```kotlin
sealed interface DataError {
    data object Network : DataError
    data object RateLimited : DataError
    data class Server(val code: Int) : DataError
    data object Unknown : DataError
}
```
Mapped from exceptions in [BaseDataSource](base-data-source.md); turned into text by `DataError.toMessageRes()` in `:core:ui`.
