# Architecture — key decisions

| Topic | Decision |
|---|---|
| UI | Jetpack Compose, Material 3 (dynamic color + light/dark) |
| Presentation | MVI with reducer (`BaseMviViewModel`); search fed by a cancellable `flatMapLatest` flow |
| Navigation | Navigation 3; feature-owned entries; assisted injection for arguments |
| DI | Hilt |
| Errors | `Outcome<T, DataError>` (errors as values) |
| HTTP / JSON | Retrofit 3 + kotlinx.serialization |
| Images | Coil (shares the OkHttp client) |
| Cache | In-memory, TTL 5 min, separate cache data sources over a generic engine |
| Build | Convention plugins (`showscout.*`) + version catalog, latest stable versions |
| Quality | Spotless + ktlint, detekt (+ Compose rules), Kover |
| Tests | JUnit 4, MockK, Turbine, coroutines-test; E2E on emulator with MockWebServer |
| Compose stability | Strong skipping (no `@Immutable` unless the compiler reports instability) |
