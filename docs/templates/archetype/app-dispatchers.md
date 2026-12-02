# Archetype — AppDispatchers

`:core:common` · pkg `core.common.dispatchers` (pure Kotlin)

```kotlin
interface AppDispatchers {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}

class DefaultAppDispatchers : AppDispatchers {
    override val io = Dispatchers.IO
    override val default = Dispatchers.Default
    override val main = Dispatchers.Main
}
```
Bound in `CoreDataModule` (`:core:architecture:data`). Tests pass a `TestDispatcher` for all three.
