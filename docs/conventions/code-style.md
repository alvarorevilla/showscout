# Conventions — code style & static analysis

- Official Kotlin style, 4 spaces, 120 columns, trailing commas, no wildcard imports.
- One public type per file; named constants; exhaustive `when` without a catch-all `else`.
- **Spotless + ktlint** format and enforce style. **detekt** (with Compose rules) runs static analysis.
- Forbidden: `!!`, `GlobalScope`, `runBlocking` on main, hardcoded dispatchers in tested classes, `collectAsState` (use `collectAsStateWithLifecycle`), `runCatching` in suspend code, swallowing `CancellationException`, DTOs/entities in the UI, logic inside `@Provides`.
- Compose stability: rely on strong skipping; add `@Immutable` only when the compiler reports an unstable type.

```
./gradlew spotlessApply      # format
./gradlew spotlessCheck detekt
```
