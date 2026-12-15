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
- **Structural rules are proven on samples.** A rule on imports, parents or visibility runs its own check on sample
  files in `src/test/resources/samples` (`sampleFile`), parsed by Konsist like the code and never compiled: one
  sample it must report and one it must not. *Rejected:* writing samples at run time (Konsist lists the project's
  files once, so a file written later is not found).
- **Text rules share one walk.** `DocsLinksTest`, `NotNullAssertionRulesTest` and `PublicModifierRulesTest` read files through `SourceFiles.kt`
  (`repoRoot`, `sourceFiles(extensions)`), so they skip the same folders; `StringLiteralRulesTest` reads Konsist's
  files and shares only the text helpers (`blanked`, `lineAt`). The Kotlin token scan is `KotlinTokens.kt`
  (`kotlinToken`, `codeOnly`), so the `!!` and string rules agree on what is code.
- **`strict = true` on every Konsist assertion.** Konsist fails a strict assertion on an empty list. A filter that silently matches nothing (a renamed package, a moved suffix) would otherwise let the rule pass by checking nothing. *Rejected:* `strict = false`, which passes on an empty scope.

## Template
```kotlin
// :architecture-tests · ProductionScope.kt
/** Root package of the app; rules only look at our own code, never at libraries. */
internal const val ROOT_PACKAGE = "com.alvarorevilla.showscout"

/** Package of every feature module. */
internal const val FEATURE_PACKAGE = "$ROOT_PACKAGE.feature"

/** Package of every core module (`core.common`, `core.architecture.data`…). */
internal const val CORE_PACKAGE = "$ROOT_PACKAGE.core"

/** Package of `:core:ui` (screen states, error texts): UI, so data never imports it. */
internal const val CORE_UI_PACKAGE = "$CORE_PACKAGE.ui"

/** Package of `:core:designsystem` (theme, components, `AppLocale`): UI, so data never imports it. */
internal const val CORE_DESIGN_SYSTEM_PACKAGE = "$CORE_PACKAGE.designsystem"

/**
 * Layer names as they appear as package segments (`feature.shows.domain`,
 * `core.architecture.data`).
 */
internal const val DOMAIN_LAYER = "domain"
internal const val DATA_LAYER = "data"
internal const val PRESENTATION_LAYER = "presentation"

/** Android framework and Compose UI packages, forbidden in domain. */
internal const val ANDROID_PACKAGE = "android."
internal const val COMPOSE_PACKAGE = "androidx.compose"

/** Name suffixes and base types of the archetype. */
internal const val REPOSITORY_SUFFIX = "Repository"
internal const val IMPL_SUFFIX = "Impl"
internal const val REPOSITORY_IMPL_SUFFIX = "$REPOSITORY_SUFFIX$IMPL_SUFFIX"
internal const val USE_CASE = "UseCase"
internal const val VIEW_MODEL_SUFFIX = "ViewModel"
internal const val BASE_MVI_VIEW_MODEL = "BaseMviViewModel"
internal const val REMOTE_DATA_SOURCE_IMPL_SUFFIX = "RemoteDataSourceImpl"
internal const val BASE_DATA_SOURCE = "BaseDataSource"
internal const val BASE_REPOSITORY = "BaseRepository"
internal const val CACHE_DATA_SOURCE_SUFFIX = "CacheDataSource"
internal const val CACHE_PACKAGE_PATTERN = "..cache.."
internal const val UI_MODEL_SUFFIX = "UiModel"

/** Package segment of the domain entities (`feature.shows.domain.model`). */
internal const val MODEL_PACKAGE = "model"

/** Package segment of the domain's repository ports (`feature.shows.domain.repository`). */
internal const val REPOSITORY_PACKAGE = "repository"

/** Separates a simple name from its package in an import. */
internal const val PACKAGE_SEPARATOR = '.'

/** A Kotlin identifier, to read the type names out of `List<Show>` or `Schedule?`. */
private const val IDENTIFIER_PATTERN = "\\w+"
internal val identifier = Regex(IDENTIFIER_PATTERN)

/** Coroutine dispatchers: only these two production files (and test support) may reference them. */
internal const val DEFAULT_APP_DISPATCHERS = "DefaultAppDispatchers"
internal const val OBSERVE_EFFECTS = "ObserveEffects"

/**
 * Packages of the test-support modules (`:core:testing`, `:feature:<name>:testing`): test code that
 * lives in `src/main`. Matched exactly, so a `testing` package elsewhere is still production code.
 */
private const val TEST_SUPPORT_SUFFIX_PATTERN = "\\.(core|feature\\.[a-z]+)\\.testing(\\..+)?"
internal val testSupportPackage = Regex(Regex.escape(ROOT_PACKAGE) + TEST_SUPPORT_SUFFIX_PATTERN)

/** MVI types that must each live in their own file (results included). */
internal const val STATE_SUFFIX = "State"
internal const val EVENT_SUFFIX = "Event"
internal const val EFFECT_SUFFIX = "Effect"
internal const val CONTENT_SUFFIX = "Content"
internal const val RESULT_SUFFIX = "Result"
internal val mviTypeSuffixes =
    listOf(STATE_SUFFIX, EVENT_SUFFIX, RESULT_SUFFIX, EFFECT_SUFFIX, CONTENT_SUFFIX)

/**
 * Production sources of every module. Test sources are excluded on purpose:
 * the rules describe the shipped architecture.
 */
internal val productionScope: KoScope
    get() = Konsist.scopeFromProduction()

/** True when the package belongs to the given layer, e.g. `….feature.shows.domain.usecase`. */
internal fun String?.isInLayer(layer: String): Boolean =
    this?.split(PACKAGE_SEPARATOR)?.contains(layer) == true

/** True when this package is [root] or one of its subpackages (`core.ui`, not `core.uikit`). */
internal fun String?.isInPackage(root: String): Boolean =
    this == root || this?.startsWith(root + PACKAGE_SEPARATOR) == true

/** True for imports of our own packages of the given layer. */
internal fun String.isOwnLayerImport(layer: String): Boolean =
    startsWith(ROOT_PACKAGE) && isInLayer(layer)

/** Start of the type arguments in a parent's name, e.g. `UseCase<String, Int>`. */
private const val TYPE_ARGUMENTS_START = '<'

/**
 * True when the class extends or implements [name], ignoring type arguments: Konsist reports
 * `UseCase<String, ShowOutcome<List<Show>>>` as the parent's name, not `UseCase`.
 */
internal fun KoClassDeclaration.hasParentNamed(name: String): Boolean =
    parents().any { parent -> parent.name.substringBefore(TYPE_ARGUMENTS_START).trim() == name }

// :architecture-tests · KonsistSamples.kt
/** Samples parsed by Konsist, never compiled (they live in test resources). */
internal const val SAMPLES_DIRECTORY = "architecture-tests/src/test/resources/samples"

/**
 * The sample file [name] (without its extension), so a rule's own check runs on code Konsist
 * parsed, as it runs on the production code.
 */
internal fun sampleFile(name: String): KoFileDeclaration =
    Konsist.scopeFromDirectory(SAMPLES_DIRECTORY).files.single { it.name == name }

// :architecture-tests · LayerRulesTest.kt
/** Samples: presentation importing a domain repository port, and importing a use case. */
private const val REPOSITORY_IMPORT = "RepositoryImport"
private const val USE_CASE_IMPORT = "UseCaseImport"

/** Dependency direction `presentation → domain ← data`, checked import by import. */
class LayerRulesTest {

    @Test
    fun `GIVEN domain files WHEN imports inspected THEN no data, presentation, Android, Compose`() {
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

    @Test
    fun `GIVEN presentation files WHEN inspecting imports THEN nothing from data`() {
        // Given
        val presentationFiles =
            productionScope.files.filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }

        // Then
        presentationFiles.assertFalse(strict = true) { file ->
            file.imports.any { it.name.isOwnLayerImport(DATA_LAYER) }
        }
    }

    /**
     * Presentation reaches the domain through use cases only: a repository port called from a
     * ViewModel would skip the rules the use case applies (the query parse, the highly rated
     * ranking). Strict: the rule fails if no presentation file is found.
     */
    @Test
    fun `GIVEN presentation files WHEN inspecting imports THEN no domain repository`() {
        // Given
        val presentationFiles =
            productionScope.files.filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }

        // Then
        presentationFiles.assertFalse(strict = true) { it.importsDomainRepository() }
    }

    @Test
    fun `GIVEN a domain repository import and a use case import WHEN checked THEN only the first`() {
        // When
        val found = listOf(
            sampleFile(REPOSITORY_IMPORT),
            sampleFile(USE_CASE_IMPORT)
        ).map { it.importsDomainRepository() }

        // Then
        assertEquals(listOf(true, false), found)
    }

    /**
     * A UI model is what composables receive, so it holds presentation values only. Checked on the
     * types of its properties, not on its file's imports: the mapper next to it reads the domain
     * entity on purpose. Strict: the rule fails if no UI model is found.
     */
    @Test
    fun `GIVEN UI models WHEN inspecting their properties THEN no domain model type`() {
        // Given
        val uiModels = productionScope.classes()
            .withNameEndingWith(UI_MODEL_SUFFIX)
            .filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }

        // Then
        uiModels.assertFalse(strict = true) { uiModel ->
            val domainModels = uiModel.containingFile.imports
                .map { it.name }
                .filter { it.isOwnLayerImport(DOMAIN_LAYER) && it.isInLayer(MODEL_PACKAGE) }
                .map { it.substringAfterLast(PACKAGE_SEPARATOR) }
            val propertyTypes =
                uiModel.primaryConstructor?.parameters.orEmpty().map { it.type.text } +
                    uiModel.properties().mapNotNull { it.type?.text }
            propertyTypes.any { type ->
                identifier.findAll(type).any { token -> token.value in domainModels }
            }
        }
    }

    /** Whether the file imports a repository port of a domain (`….domain.repository.X`). */
    private fun KoFileDeclaration.importsDomainRepository(): Boolean = imports.any { import ->
        import.name.isOwnLayerImport(DOMAIN_LAYER) && import.name.isInLayer(REPOSITORY_PACKAGE)
    }
}

// :architecture-tests · PortAndAdapterRulesTest.kt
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

// :architecture-tests · InheritanceRulesTest.kt
/**
 * Observes the settings: returns a `Flow`, so it is a plain function, not a `suspend` `UseCase`.
 */
private const val OBSERVE_SETTINGS_USE_CASE = "ObserveSettingsUseCase"

/**
 * The settings repository: [BASE_REPOSITORY] holds one policy, `cacheFirst`, which reads a cache
 * before a source and returns an `Outcome`. Settings has no cache (DataStore keeps the value in
 * memory) and returns no `Outcome` (decision "Preference errors"), so the base would change
 * nothing; it stays the archetype of the cached repositories that return `Outcome`. *Rejected:*
 * extending the base anyway (a parent that does nothing, only to satisfy this rule).
 */
private const val SETTINGS_REPOSITORY_IMPL = "SettingsRepositoryImpl"

/** The exempt class by its full name, so a class with the same name elsewhere is still covered. */
private const val SETTINGS_REPOSITORY_IMPL_FQN =
    "com.alvarorevilla.showscout.feature.settings.data.repository.$SETTINGS_REPOSITORY_IMPL"

/** Sample: one repository implementation extends the base, the other only its port. */
private const val REPOSITORIES = "Repositories"
private const val WITH_BASE = "WithBaseRepositoryImpl"
private const val WITHOUT_BASE = "WithoutBaseRepositoryImpl"

/**
 * Every class of a kind extends its archetype base, so all of them behave the same way. Two
 * exceptions, both in settings: [OBSERVE_SETTINGS_USE_CASE], which returns a `Flow` instead of one
 * result, and [SETTINGS_REPOSITORY_IMPL], which has no cache and no `Outcome`.
 */
class InheritanceRulesTest {

    @Test
    fun `GIVEN use cases WHEN inspected THEN they implement UseCase`() {
        // Given
        val classes = productionScope.classes().withNameEndingWith(USE_CASE)
            .filterNot { it.name == OBSERVE_SETTINGS_USE_CASE }

        // Then
        classes.assertTrue(strict = true) { it.hasParentNamed(USE_CASE) }
    }

    @Test
    fun `GIVEN view models WHEN inspected THEN they extend BaseMviViewModel`() {
        // Given
        val classes = productionScope.classes().withNameEndingWith(VIEW_MODEL_SUFFIX)
            .filterNot { it.name == BASE_MVI_VIEW_MODEL }

        // Then
        classes.assertTrue(strict = true) { it.hasParentNamed(BASE_MVI_VIEW_MODEL) }
    }

    @Test
    fun `GIVEN remote data source implementations WHEN inspected THEN they extend the base`() {
        // Given
        val classes = productionScope.classes().withNameEndingWith(REMOTE_DATA_SOURCE_IMPL_SUFFIX)

        // Then
        classes.assertTrue(strict = true) { it.hasParentNamed(BASE_DATA_SOURCE) }
    }

    /**
     * One base for every repository that returns `Outcome`: a policy added to it (as `cacheFirst`
     * is) reaches all of them, and a repository is recognizable by its type.
     */
    @Test
    fun `GIVEN repository implementations WHEN inspected THEN they extend BaseRepository`() {
        // Given
        val classes = productionScope.classes().repositoryImplementations()

        // Then
        classes.assertTrue(strict = true) { it.extendsBaseRepository() }
    }

    @Test
    fun `GIVEN a lookalike of the settings repository elsewhere WHEN listed THEN it is covered`() {
        // Given
        val repositories = sampleFile(REPOSITORIES).classes().repositoryImplementations()

        // When
        val covered = repositories.map { it.name }

        // Then: only the real settings repository is exempt, not every class with its name
        assertEquals(listOf(WITH_BASE, WITHOUT_BASE, SETTINGS_REPOSITORY_IMPL), covered)
    }

    @Test
    fun `GIVEN a repository with and one without the base WHEN checked THEN only the first`() {
        // Given
        val repositories = sampleFile(REPOSITORIES).classes().repositoryImplementations()

        // When
        val extending = repositories.filter { it.extendsBaseRepository() }.map { it.name }

        // Then
        assertEquals(listOf(WITH_BASE), extending)
    }

    /**
     * The repositories the rule covers, every `*RepositoryImpl` but [SETTINGS_REPOSITORY_IMPL_FQN].
     * Shared, with [extendsBaseRepository], by the production test and its sample test so both
     * run the same code. *Rejected:* each test with its own copy (a change to one would leave the
     * self-test proving a rule that no longer runs).
     */
    private fun List<KoClassDeclaration>.repositoryImplementations(): List<KoClassDeclaration> =
        withNameEndingWith(REPOSITORY_IMPL_SUFFIX)
            .filterNot { it.fullyQualifiedName == SETTINGS_REPOSITORY_IMPL_FQN }

    /** The rule's one check, shared like [repositoryImplementations]. */
    private fun KoClassDeclaration.extendsBaseRepository(): Boolean =
        hasParentNamed(BASE_REPOSITORY)
}
```
`NamingRulesTest` and `DesignSystemRulesTest` follow the same shape, with their constants in `ProductionScope.kt`.

## Checklist of cases
- No string literal outside a `const val` (`StringLiteralRulesTest`, all Kotlin sources including tests).
- Domain does not import data, presentation or Android UI.
- Presentation does not import data, nor a domain `repository` package: it goes through use cases.
- Data does not import presentation, `core.ui` or `core.designsystem` (`core.uikit` is not `core.ui`).
- `*RepositoryImpl` is `internal` and implements a `*Repository` interface from domain.
- Use cases implement `UseCase`; ViewModels extend `BaseMviViewModel`; remote data sources extend `BaseDataSource`;
  repository implementations extend `BaseRepository`, except `SettingsRepositoryImpl` (no cache, no `Outcome`).
- Top-level presentation `*Result` types are `internal` or `private` (`VisibilityRulesTest`).
- Use cases never catch: `try`/`catch` with or without a space, the Flow `.catch` operator, any stdlib `*Catching`
  (`runCatching`, `mapCatching`, `recoverCatching`) or the Flow `retry` / `retryWhen`, read in code only with samples
  for each form (`UseCaseRulesTest`).
- Each rule on imports, parents or visibility has a self-test on a sample file in `src/test/resources/samples`
  (parsed by Konsist, never compiled): one sample it must report, one it must not. The production test and its
  sample test call the same check function, so the self-test proves the rule that runs.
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
- No `public` modifier in any `.kt` or `.kts` file, outside strings, comments and backticked names (`PublicModifierRulesTest`).
- Only `:core:designsystem`'s `locale` package (`AppLocale`, `appResources`) uses `java.util.Locale` (imported or
  fully qualified), Compose's `Locale` / `LocaleList` (imported or `.current`), `Locale.getDefault` or the
  configuration's `locales`, with samples for each form (`LocaleRulesTest`).
- **Inputs:** `:architecture-tests` declares every `.kt` and `.kts` file of the project, and the docs with what they
  link to (images, `.txt` files, `LICENSE`), as task inputs.
  Without them Gradle reuses the last result and a violation in another module passes the normal check.
