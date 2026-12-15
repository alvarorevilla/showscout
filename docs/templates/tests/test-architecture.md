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
- **Text rules share one walk.** `DocsLinksTest`, `ForbiddenCallsRulesTest`, `NotNullAssertionRulesTest` and `PublicModifierRulesTest` read files through `SourceFiles.kt`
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

/**
 * Package of `:core:designsystem` (theme, components, `AppLocale`): UI, so data never imports it.
 */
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

/**
 * Samples: data importing presentation, `:core:ui`, `:core:designsystem`, and a package only named
 * like `core.ui`.
 */
private const val PRESENTATION_IMPORT = "PresentationImport"
private const val CORE_UI_IMPORT = "CoreUiImport"
private const val DESIGN_SYSTEM_IMPORT = "DesignSystemImport"
private const val CORE_UI_LOOKALIKE_IMPORT = "CoreUiLookalikeImport"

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
    fun `GIVEN a repository import and a use case import WHEN checked THEN only the first`() {
        // When
        val found = listOf(
            sampleFile(REPOSITORY_IMPORT),
            sampleFile(USE_CASE_IMPORT)
        ).map { it.importsDomainRepository() }

        // Then
        assertEquals(listOf(true, false), found)
    }

    /**
     * Data hands domain values to the domain only: what the screen shows (UI models, error texts
     * of `:core:ui`, the theme and `AppLocale` of `:core:designsystem`) is presentation's choice.
     * Gradle already keeps those modules off the data modules' classpath; this rule keeps the
     * intent if someone adds the dependency.
     */
    @Test
    fun `GIVEN data files WHEN inspecting imports THEN no presentation, ui or design system`() {
        // Given
        val dataFiles = productionScope.files.filter { it.packagee?.name.isInLayer(DATA_LAYER) }

        // Then
        dataFiles.assertFalse(strict = true) { it.importsUi() }
    }

    @Test
    fun `GIVEN UI and lookalike imports WHEN checked THEN all but the lookalike`() {
        // When
        val found = listOf(
            sampleFile(PRESENTATION_IMPORT),
            sampleFile(CORE_UI_IMPORT),
            sampleFile(DESIGN_SYSTEM_IMPORT),
            sampleFile(CORE_UI_LOOKALIKE_IMPORT)
        ).map { it.importsUi() }

        // Then
        assertEquals(listOf(true, true, true, false), found)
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

    /**
     * Whether the file imports presentation code of any module, `:core:ui` or `:core:designsystem`.
     */
    private fun KoFileDeclaration.importsUi(): Boolean = imports.any { import ->
        import.name.isOwnLayerImport(PRESENTATION_LAYER) ||
            import.name.isInPackage(CORE_UI_PACKAGE) ||
            import.name.isInPackage(CORE_DESIGN_SYSTEM_PACKAGE)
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

// :architecture-tests · SourceFiles.kt
/** Set by `architecture-tests/build.gradle.kts`: the repository root, for rules that walk files. */
private const val ROOT_DIR_PROPERTY = "showscout.rootDir"

/** Kotlin sources and Gradle scripts, as `File.extension` gives them. */
internal const val KOTLIN_EXTENSION = "kt"
internal const val SCRIPT_EXTENSION = "kts"
internal const val MARKDOWN_EXTENSION = "md"

/** Generated or tool folders: not our code. */
private const val BUILD_DIR = "build"
private const val GRADLE_DIR = ".gradle"
private const val KOTLIN_DIR = ".kotlin"
private const val GIT_DIR = ".git"
private const val IDEA_DIR = ".idea"

/** Claude Code creates agent worktrees here: other branches' code. */
private const val CLAUDE_DIR = ".claude"
private val skippedDirectories =
    setOf(BUILD_DIR, GRADLE_DIR, KOTLIN_DIR, GIT_DIR, IDEA_DIR, CLAUDE_DIR)

private const val NEW_LINE = '\n'
private const val BLANK = ' '

/** The repository root. */
internal val repoRoot: File
    get() = File(checkNotNull(System.getProperty(ROOT_DIR_PROPERTY)))

/**
 * Every file of the repository with one of [extensions], skipping build output, tool state and
 * agent worktrees. One walk for every rule that reads files, so they all skip the same folders.
 */
internal fun sourceFiles(vararg extensions: String): List<File> = repoRoot.walkTopDown()
    .onEnter { it.name !in skippedDirectories }
    .filter { it.isFile && it.extension in extensions }
    .toList()

/** [this] with every character blanked except line breaks, so offsets and line numbers stay. */
internal fun String.blanked(): String =
    map { char -> if (char == NEW_LINE) NEW_LINE else BLANK }.joinToString(String())

/** The 1-based line of [offset] in [this]. */
internal fun String.lineAt(offset: Int): Int = substring(0, offset).count { it == NEW_LINE } + 1

// :architecture-tests · KotlinTokens.kt
/**
 * Tokens scanned in a single pass, in this order: raw strings, strings, char literals, block
 * comments and line comments. Scanning them together means a comment marker written inside a
 * string (as in a URL) belongs to the string, and a quote char literal never opens a string.
 */
private const val TOKEN_PATTERN = "\"\"\"[\\s\\S]*?\"\"\"" +
    "|\"(?:[^\"\\\\\\n]|\\\\.)*\"" +
    "|'(?:[^'\\\\\\n]|\\\\.)*'" +
    "|/\\*[\\s\\S]*?\\*/" +
    "|//[^\\n]*"

/**
 * Shared by every rule that reads Kotlin text, directly (string literals, `!!`) or through
 * [codeOnly] (dispatchers, design system, locale, module, cancellation and use-case rules), so all
 * agree on what is code.
 */
internal val kotlinToken = Regex(TOKEN_PATTERN)

/**
 * [this] with every string, char literal and comment blanked out, keeping offsets and line breaks
 * so line numbers stay right. What remains is code only.
 */
internal fun String.codeOnly(): String = kotlinToken.replace(this) { token ->
    token.value.blanked()
}

// :architecture-tests · ForbiddenCallsRulesTest.kt
private const val GLOBAL_SCOPE_PATTERN = "\\bGlobalScope\\b"
private const val RUN_BLOCKING_PATTERN = "\\brunBlocking\\b"

/** Not `collectAsStateWithLifecycle`: the word boundary stops at `State`. */
private const val COLLECT_AS_STATE_PATTERN = "\\bcollectAsState\\b"
private const val VIOLATIONS_MESSAGE =
    "GlobalScope, runBlocking and collectAsState are forbidden (see code-style.md):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_SEPARATOR = ":"

/**
 * The tests where real Coil threads do the work (testing.md): virtual time cannot wait for them.
 */
private const val IMAGE_LOADER_TEST =
    "app/src/test/kotlin/com/alvarorevilla/showscout/ImageLoaderTest.kt"
private const val COIL_IMAGE_PRELOADER_TEST =
    "app/src/test/kotlin/com/alvarorevilla/showscout/image/CoilImagePreloaderTest.kt"
private const val SCOUT_ASYNC_IMAGE_TEST = "core/designsystem/src/test/kotlin/com/alvarorevilla/" +
    "showscout/core/designsystem/component/ScoutAsyncImageTest.kt"

private val globalScopeCall = Regex(GLOBAL_SCOPE_PATTERN)
private val runBlockingCall = Regex(RUN_BLOCKING_PATTERN)
private val collectAsStateCall = Regex(COLLECT_AS_STATE_PATTERN)
private val runBlockingTests =
    setOf(IMAGE_LOADER_TEST, COIL_IMAGE_PRELOADER_TEST, SCOUT_ASYNC_IMAGE_TEST)

/**
 * The forbidden calls of code-style.md fail the build: `GlobalScope` (never cancelled),
 * `runBlocking` (freezes the thread it runs on; allowed only in the tests listed above, by path)
 * and `collectAsState` (keeps collecting in the background). Every `.kt` and `.kts` file
 * is scanned, ignoring strings, chars and comments. *Rejected:* detekt, whose coroutine rules cover
 * `GlobalScope` only, so the other two would need a second mechanism.
 */
class ForbiddenCallsRulesTest {

    @Test
    fun `GIVEN every Kotlin file and build script WHEN scanned THEN no forbidden call`() {
        // Given
        val files = sourceFiles(KOTLIN_EXTENSION, SCRIPT_EXTENSION)
        assertTrue(files.isNotEmpty())

        // When
        val violations = files.flatMap { file ->
            val path = file.relativeTo(repoRoot).invariantSeparatorsPath
            forbiddenCallLines(file.readText(), runBlockingAllowed = path in runBlockingTests)
                .map { "$path$LOCATION_SEPARATOR$it" }
        }

        // Then
        assertTrue(
            violations.isEmpty(),
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR)
        )
    }

    @Test
    fun `GIVEN the allowlisted tests WHEN read THEN each exists and still blocks`() {
        // When: an entry that no longer blocks shows up, so the list never allows more than needed
        val stale = runBlockingTests.filterNot { path ->
            runBlockingCall.containsMatchIn(repoRoot.resolve(path).readText().codeOnly())
        }

        // Then: the message names each entry that no longer blocks
        assertEquals(emptyList(), stale)
    }

    @Test
    fun `GIVEN each forbidden call in code WHEN scanned THEN its line is reported`() {
        // When
        val lines = forbiddenCallLines(CODE_WITH_CALLS, runBlockingAllowed = false)

        // Then
        assertEquals(FORBIDDEN_LINES, lines)
    }

    @Test
    fun `GIVEN an allowlisted test WHEN scanned THEN only the blocking call is allowed`() {
        // When
        val lines = forbiddenCallLines(CODE_WITH_CALLS, runBlockingAllowed = true)

        // Then
        assertEquals(FORBIDDEN_LINES - RUN_BLOCKING_LINE, lines)
    }

    @Test
    fun `GIVEN strings, comments and the lifecycle call WHEN scanned THEN nothing`() {
        // When
        val lines = forbiddenCallLines(CODE_WITHOUT_CALLS, runBlockingAllowed = false)

        // Then
        assertEquals(emptyList(), lines)
    }

    /**
     * 1-based lines with a forbidden call in code; `runBlocking` skipped if [runBlockingAllowed].
     */
    private fun forbiddenCallLines(text: String, runBlockingAllowed: Boolean): List<Int> {
        val code = text.codeOnly()
        val rules = if (runBlockingAllowed) {
            listOf(globalScopeCall, collectAsStateCall)
        } else {
            listOf(globalScopeCall, runBlockingCall, collectAsStateCall)
        }
        return rules.flatMap { rule -> rule.findAll(code).map { text.lineAt(it.range.first) } }
            .distinct()
            .sorted()
    }

    private companion object {
        const val RUN_BLOCKING_LINE = 3
        val FORBIDDEN_LINES = listOf(1, 2, RUN_BLOCKING_LINE, 4)
        const val CODE_WITH_CALLS = "import kotlinx.coroutines.GlobalScope\n" +
            "fun start() = GlobalScope.launch { }\n" +
            "fun wait() = runBlocking { }\n" +
            "val shown by flow.collectAsState()\n"
        const val CODE_WITHOUT_CALLS = "val text = \"GlobalScope runBlocking collectAsState\"\n" +
            "// never runBlocking on main\n" +
            "/* GlobalScope is never cancelled */\n" +
            "val shown by flow.collectAsStateWithLifecycle()\n"
    }
}

// :architecture-tests · PublicModifierRulesTest.kt
private const val PUBLIC_PATTERN = "\\bpublic\\b"

/** A backticked name (test names): text, never a modifier. */
private const val BACKTICKED_NAME_PATTERN = "`[^`\\n]*`"
private const val VIOLATIONS_MESSAGE =
    "`public` is Kotlin's default and is never written (leave it out, or narrow to internal):\n"
private const val VIOLATION_SEPARATOR = "\n"
private const val LOCATION_SEPARATOR = ":"
private const val BLANK = " "

private val publicModifier = Regex(PUBLIC_PATTERN)
private val backtickedName = Regex(BACKTICKED_NAME_PATTERN)

/**
 * `public` is never written, anywhere: it is Kotlin's default, so it only repeats what the code
 * already says; a declaration is public by leaving the modifier out, or narrowed to `internal` or
 * `private`. Every `.kt` and `.kts` file is scanned, ignoring strings, chars, comments and
 * backticked names. *Rejected:* detekt `RedundantVisibilityModifier`, which reports nothing in the
 * detekt version the project runs (checked with a written `public` in main, test-fixture and
 * instrumented sources); Kotlin explicit API mode, which requires `public` instead.
 */
class PublicModifierRulesTest {

    @Test
    fun `GIVEN every Kotlin file and build script WHEN scanned THEN no public modifier`() {
        // Given
        val files = sourceFiles(KOTLIN_EXTENSION, SCRIPT_EXTENSION)
        assertTrue(files.isNotEmpty())

        // When
        val violations = files.flatMap { file ->
            publicModifierLines(file.readText()).map {
                "${file.relativeTo(repoRoot)}$LOCATION_SEPARATOR$it"
            }
        }

        // Then
        assertTrue(
            violations.isEmpty(),
            VIOLATIONS_MESSAGE + violations.joinToString(VIOLATION_SEPARATOR)
        )
    }

    @Test
    fun `GIVEN code with a public modifier WHEN scanned THEN its line is reported`() {
        // When
        val lines = publicModifierLines(CODE_WITH_PUBLIC)

        // Then
        assertEquals(listOf(PUBLIC_LINE), lines)
    }

    @Test
    fun `GIVEN the word only in strings, comments, backticked names WHEN scanned THEN nothing`() {
        // When
        val lines = publicModifierLines(CODE_WITHOUT_PUBLIC)

        // Then
        assertEquals(emptyList(), lines)
    }

    /**
     * 1-based lines with `public` in code: outside strings, chars, comments and backticked names.
     */
    private fun publicModifierLines(text: String): List<Int> {
        val code = text.codeOnly().replace(backtickedName) { BLANK.repeat(it.value.length) }
        return publicModifier.findAll(code)
            .map { text.lineAt(it.range.first) }
            .distinct()
            .sorted()
            .toList()
    }

    private companion object {
        const val PUBLIC_LINE = 2
        const val CODE_WITH_PUBLIC = "val visible = 1\npublic fun shown(): Int = visible\n"
        const val CODE_WITHOUT_PUBLIC = "val text = \"public\"\n" +
            "// a public comment\n" +
            "/* a public block */\n" +
            "fun `GIVEN a public result WHEN checked THEN fine`() = Unit\n" +
            "val published = 1\n"
    }
}
```
`NamingRulesTest` and `DesignSystemRulesTest` follow the same shape, with their constants in `ProductionScope.kt`.

## Checklist of cases
- No string literal outside a `const val` (`StringLiteralRulesTest`, all Kotlin sources including tests).
- Domain does not import data, presentation or Android UI.
- Presentation does not import data, nor a domain `repository` package: it goes through use cases.
- Data does not import presentation, `core.ui` or `core.designsystem` (`core.uikit` is not `core.ui`).
- UI models hold no domain model type (`LayerRulesTest`).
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
- No `GlobalScope`, `collectAsState` or `runBlocking` in any `.kt` or `.kts` file, outside strings, chars and
  comments; `runBlocking` only in the tests listed by path, each checked to exist and still block
  (`ForbiddenCallsRulesTest`).
- No `public` modifier in any `.kt` or `.kts` file, outside strings, comments and backticked names (`PublicModifierRulesTest`).
- Only `:core:designsystem`'s `locale` package (`AppLocale`, `appResources`) uses `java.util.Locale` (imported or
  fully qualified), Compose's `Locale` / `LocaleList` (imported or `.current`), `Locale.getDefault` or the
  configuration's `locales`, with samples for each form (`LocaleRulesTest`).
- **Inputs:** `:architecture-tests` declares every `.kt` and `.kts` file of the project, and the docs with what they
  link to (images, `.txt` files, `LICENSE`), as task inputs.
  Without them Gradle reuses the last result and a violation in another module passes the normal check.
