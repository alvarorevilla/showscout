# Test — Architecture rules (Konsist)

Location: `:architecture-tests/src/test` · tools: JUnit 4, Konsist

## What it proves
That the architecture described in the docs is the architecture in the code: dependency inversion between layers, `internal` adapters, the archetype base classes and package conventions. A rule that is only written in a document can be broken silently; a rule written as a test cannot.

## Why it is written this way
- **One dedicated JVM module.** Konsist reads the sources of the whole project from a single place, as recommended for multi-module builds. No production module depends on it.
- **Runs with the unit tests.** No separate command to forget: `testDebugUnitTest` (the pre-push check) includes it.
- **Complements Gradle.** Gradle already forbids undeclared module dependencies; Konsist checks what Gradle cannot see: imports inside a module, visibility, inheritance and naming.
- **Readable failures.** Each test asserts one rule, with a GIVEN/WHEN/THEN name that says which rule was broken.

## Template
```kotlin
class LayerRulesTest {

    @Test
    fun `GIVEN domain packages WHEN inspecting imports THEN nothing from data, presentation or Android UI`() {
        // Given
        val domainFiles = Konsist.scopeFromProject().files.filter { it.packagee?.name?.contains(".domain") == true }

        // Then
        domainFiles.assertFalse { file ->
            file.imports.any { import ->
                import.name.contains(".data.") || import.name.contains(".presentation.") ||
                    import.name.startsWith("androidx.compose") || import.name.startsWith("android.")
            }
        }
    }
}

class PortAndAdapterRulesTest {

    @Test
    fun `GIVEN repository implementations WHEN inspected THEN internal and implementing a domain interface`() {
        Konsist.scopeFromProject().classes().withNameEndingWith("RepositoryImpl").assertTrue { impl ->
            impl.hasInternalModifier && impl.parents().any { it.name.endsWith("Repository") }
        }
    }
}

class InheritanceRulesTest {

    @Test
    fun `GIVEN use cases WHEN inspected THEN they implement UseCase`() {
        Konsist.scopeFromProject().classes().withNameEndingWith("UseCase")
            .assertTrue { it.hasParentWithName("UseCase") }
    }

    @Test
    fun `GIVEN view models WHEN inspected THEN they extend BaseMviViewModel`() {
        Konsist.scopeFromProject().classes().withNameEndingWith("ViewModel")
            .filterNot { it.name == "BaseMviViewModel" }
            .assertTrue { it.hasParentWithName("BaseMviViewModel") }
    }
}
```
Verify the exact Konsist API names against the resolved version on first sync.

## Checklist of cases
- Domain does not import data, presentation or Android UI.
- Presentation does not import data.
- `*RepositoryImpl` is `internal` and implements a `*Repository` interface from domain.
- Use cases implement `UseCase`; ViewModels extend `BaseMviViewModel`; remote data sources extend `BaseDataSource`.
- Cache data sources end with `CacheDataSource` and live in a `cache` package.
- Feature modules do not import `androidx.compose.material3` or Coil; they use `Scout*` components.
- `State`, `Event` and `Effect` types each live in their own file.
