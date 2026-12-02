# Architecture — key decisions

| Topic | Decision |
|---|---|
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation 3 (serializable `NavKey` routes) |
| DI | Hilt |
| Presentation | MVI-light / UDF: a single immutable `StateFlow<UiState>` derived from the query |
| Serialization | kotlinx.serialization |
| Errors | sealed `Outcome<T, E>` (errors as values, typed) |
| HTTP | Retrofit 3 + OkHttp |
| Images | Coil |
| Build | Convention plugins (`showscout.*`) + a single version catalog |
| Tests | JUnit 4 + MockK + Turbine + Compose UI Test |
