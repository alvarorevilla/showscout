# Test — Architecture rules (Konsist)

Location: `:architecture-tests/src/test` · tools: JUnit 4, Konsist

## What it proves
That the architecture described in the docs is the architecture in the code: dependency inversion between layers, `internal` adapters, the archetype base classes and package conventions. A rule that is only written in a document can be broken silently; a rule written as a test cannot.

## Why it is written this way
- **One dedicated JVM module.** Konsist reads the sources of the whole project from a single place, as recommended for multi-module builds. No production module depends on it.
- **Runs with the unit tests.** No separate command to forget: `testDebugUnitTest` (the pre-push check) includes it.
- **Complements Gradle.** Gradle already forbids undeclared module dependencies; Konsist checks what Gradle cannot see: imports inside a module, visibility, inheritance and naming.
- **Readable failures.** Each test asserts one rule, with a GIVEN/WHEN/THEN name that says which rule was broken.
- **Production code only.** `productionScope` (`Konsist.scopeFromProduction()`) excludes test sources: the rules describe the shipped architecture.
- **Names and packages defined once.** `ProductionScope.kt` holds every suffix, base type and package the rules compare against as `internal const val`, plus the `isInLayer` / `isOwnLayerImport` helpers; the tests contain no string literals.
- **Text rules share one walk.** `DocsLinksTest` and `NotNullAssertionRulesTest` read files through `SourceFiles.kt`
  (`repoRoot`, `sourceFiles(extensions)`), so they skip the same folders; `StringLiteralRulesTest` reads Konsist's
  files and shares only the text helpers (`blanked`, `lineAt`). The Kotlin token scan is `KotlinTokens.kt`
  (`kotlinToken`, `codeOnly`), so the `!!` and string rules agree on what is code.
- **`strict = true` on every Konsist assertion.** Konsist fails a strict assertion on an empty list. A filter that silently matches nothing (a renamed package, a moved suffix) would otherwise let the rule pass by checking nothing. *Rejected:* `strict = false`, which passes on an empty scope.

## Template
```kotlin
// ProductionScope.kt — every name and package the rules compare against, defined once.
internal const val ROOT_PACKAGE = "com.alvarorevilla.showscout"
internal const val DOMAIN_LAYER = "domain"
internal const val DATA_LAYER = "data"
internal const val PRESENTATION_LAYER = "presentation"
internal const val ANDROID_PACKAGE = "android."
internal const val COMPOSE_PACKAGE = "androidx.compose"
internal const val REPOSITORY_SUFFIX = "Repository"
internal const val IMPL_SUFFIX = "Impl"
internal const val REPOSITORY_IMPL_SUFFIX = "$REPOSITORY_SUFFIX$IMPL_SUFFIX"
internal const val USE_CASE = "UseCase"
internal const val VIEW_MODEL_SUFFIX = "ViewModel"
internal const val BASE_MVI_VIEW_MODEL = "BaseMviViewModel"

/** Production sources of every module; test sources are excluded on purpose. */
internal val productionScope: KoScope
    get() = Konsist.scopeFromProduction()

/** True when the package belongs to the given layer, e.g. `….feature.shows.domain.usecase`. */
internal fun String?.isInLayer(layer: String): Boolean = this?.split('.')?.contains(layer) == true

/** True for imports of our own packages of the given layer. */
internal fun String.isOwnLayerImport(layer: String): Boolean =
    startsWith(ROOT_PACKAGE) && isInLayer(layer)

// LayerRulesTest.kt
/** Dependency direction `presentation → domain ← data`, checked import by import. */
class LayerRulesTest {

    @Test
    fun `GIVEN domain files WHEN inspecting imports THEN no data, presentation, Android or Compose`() {
        // Given
        val domainFiles = productionScope.files.filter { it.packagee?.name.isInLayer(DOMAIN_LAYER) }

        // Then
        domainFiles.assertFalse(strict = true) { file ->
            file.imports.any { import ->
                val name = import.name
                name.isOwnLayerImport(DATA_LAYER) ||
                    name.isOwnLayerImport(PRESENTATION_LAYER) ||
                    name.startsWith(ANDROID_PACKAGE) ||
                    name.startsWith(COMPOSE_PACKAGE)
            }
        }
    }
}

// PortAndAdapterRulesTest.kt
/** Domain defines the port (`XRepository`); data implements it with an `internal` adapter. */
class PortAndAdapterRulesTest {

    @Test
    fun `GIVEN repository implementations WHEN inspected THEN internal, implementing a port`() {
        // Given
        val implementations = productionScope.classes().withNameEndingWith(REPOSITORY_IMPL_SUFFIX)

        // Then
        implementations.assertTrue(strict = true) { impl ->
            val portName = impl.name.removeSuffix(IMPL_SUFFIX)
            impl.hasInternalModifier &&
                impl.parents().any { parent ->
                    parent.name == portName &&
                        parent.sourceDeclaration?.asInterfaceDeclaration()?.packagee?.name
                            .isInLayer(DOMAIN_LAYER)
                }
        }
    }
}

// InheritanceRulesTest.kt
/** Every class of a kind extends its archetype base, so all of them behave the same way. */
class InheritanceRulesTest {

    @Test
    fun `GIVEN use cases WHEN inspected THEN they implement UseCase`() {
        productionScope.classes().withNameEndingWith(USE_CASE)
            .assertTrue(strict = true) { it.hasParentNamed(USE_CASE) }
    }

    @Test
    fun `GIVEN view models WHEN inspected THEN they extend BaseMviViewModel`() {
        productionScope.classes().withNameEndingWith(VIEW_MODEL_SUFFIX)
            .filterNot { it.name == BASE_MVI_VIEW_MODEL }
            .assertTrue(strict = true) { it.hasParentNamed(BASE_MVI_VIEW_MODEL) }
    }
}
```
`NamingRulesTest` and `DesignSystemRulesTest` follow the same shape, with their constants in `ProductionScope.kt`.

## Checklist of cases
- No string literal outside a `const val` (`StringLiteralRulesTest`, all Kotlin sources including tests).
- Domain does not import data, presentation or Android UI.
- Presentation does not import data.
- `*RepositoryImpl` is `internal` and implements a `*Repository` interface from domain.
- Use cases implement `UseCase`; ViewModels extend `BaseMviViewModel`; remote data sources extend `BaseDataSource`.
- Cache data sources end with `CacheDataSource`, live in a `cache` package and are `@Singleton` (strict: the rule fails
  if no cache exists, so it never passes by checking nothing).
- Feature modules do not use `androidx.compose.material3` or Coil, imported or fully qualified (read in code only,
  with samples for each form); they use `Scout*` components (`DesignSystemRulesTest`).
- `core` never references a feature package; a feature never references another feature's package, imported or fully
  qualified (`ModuleRulesTest`, with samples).
- No `runCatching` in production code: a lambda given to `launch`, `flow { }` or an operator is suspend code without
  the keyword, so the rule covers every file instead of guessing which are suspend (`CancellationRulesTest`, with
  samples).
- `State`, `Event`, `Result` and `Effect` types each live in their own file.
- Only `DefaultAppDispatchers` and `ObserveEffects` (UI, main thread) use `Dispatchers` in production code: its
  import, an import of a member (`Dispatchers.IO`) or a fully qualified use, read in code only (strings and comments
  left out), with samples that prove each form is caught (`DispatchersRulesTest`). A wildcard
  `kotlinx.coroutines.*` import cannot hide a use: ktlint's `no-wildcard-imports` already fails the build.
- No `!!` in any `.kt` or `.kts` file, outside strings and comments (`NotNullAssertionRulesTest`).
- Only `:core:designsystem`'s `locale` package (`AppLocale`, `appResources`) uses `java.util.Locale` (imported or
  fully qualified), Compose's `Locale` / `LocaleList` (imported or `.current`), `Locale.getDefault` or the
  configuration's `locales`, with samples for each form (`LocaleRulesTest`).
- **Inputs:** `:architecture-tests` declares every `.kt` and `.kts` file of the project, and the docs with what they
  link to (images, `.txt` files, `LICENSE`), as task inputs.
  Without them Gradle reuses the last result and a violation in another module passes the normal check.
