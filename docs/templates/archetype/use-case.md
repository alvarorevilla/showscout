# Archetype — UseCase

`:core:architecture:domain` · pkg `core.architecture.domain.usecase`

```kotlin
interface UseCase<in P, out R> {
    suspend operator fun invoke(params: P): R
}
```
Use `Unit` as `P` when there are no parameters. Implementations: [use case](../classes/use-case.md).
