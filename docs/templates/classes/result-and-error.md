# Result & error (Outcome + SearchError)

- `Outcome`: `:core:common` · pkg `core.common.result`
- `SearchError` + `ShowOutcome` typealias: `:feature:shows:domain` · pkg `domain.error`

```kotlin
// :core:common
sealed interface Outcome<out T, out E> {
    data class Success<T>(val value: T) : Outcome<T, Nothing>
    data class Failure<E>(val error: E) : Outcome<Nothing, E>
}
inline fun <T, E, R> Outcome<T, E>.fold(onSuccess: (T) -> R, onFailure: (E) -> R): R = when (this) {
    is Outcome.Success -> onSuccess(value)
    is Outcome.Failure -> onFailure(error)
}

// domain
sealed interface SearchError { data object Network; data object RateLimited; data object Unknown }
typealias ShowOutcome<T> = Outcome<T, SearchError>
```
