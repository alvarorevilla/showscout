package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration

/** Root package of the app; rules only look at our own code, never at libraries. */
internal const val ROOT_PACKAGE = "com.alvarorevilla.showscout"

/** Package of every feature module. */
internal const val FEATURE_PACKAGE = "$ROOT_PACKAGE.feature"

/** Layer names as they appear as package segments (`feature.shows.domain`, `core.architecture.data`). */
internal const val DOMAIN_LAYER = "domain"
internal const val DATA_LAYER = "data"
internal const val PRESENTATION_LAYER = "presentation"

/** Android framework and Compose UI packages, forbidden in domain. */
internal const val ANDROID_PACKAGE = "android."
internal const val COMPOSE_PACKAGE = "androidx.compose"

/** UI libraries features never import: they use the `Scout*` components instead. */
internal const val MATERIAL3_PACKAGE = "androidx.compose.material3"
internal const val COIL_PACKAGE = "coil3"

/** Name suffixes and base types of the archetype. */
internal const val REPOSITORY_SUFFIX = "Repository"
internal const val IMPL_SUFFIX = "Impl"
internal const val REPOSITORY_IMPL_SUFFIX = "$REPOSITORY_SUFFIX$IMPL_SUFFIX"
internal const val USE_CASE = "UseCase"
internal const val VIEW_MODEL_SUFFIX = "ViewModel"
internal const val BASE_MVI_VIEW_MODEL = "BaseMviViewModel"
internal const val REMOTE_DATA_SOURCE_IMPL_SUFFIX = "RemoteDataSourceImpl"
internal const val BASE_DATA_SOURCE = "BaseDataSource"
internal const val CACHE_DATA_SOURCE_SUFFIX = "CacheDataSource"
internal const val CACHE_PACKAGE_PATTERN = "..cache.."
internal const val UI_MODEL_SUFFIX = "UiModel"

/** Package segment of the domain entities (`feature.shows.domain.model`). */
internal const val MODEL_PACKAGE = "model"

/** Separates a simple name from its package in an import. */
internal const val PACKAGE_SEPARATOR = '.'

/** A Kotlin identifier, to read the type names out of `List<Show>` or `Schedule?`. */
private const val IDENTIFIER_PATTERN = "\\w+"
internal val identifier = Regex(IDENTIFIER_PATTERN)

/** Coroutine dispatchers: only these two production files may reference them. */
internal const val DISPATCHERS_IMPORT = "kotlinx.coroutines.Dispatchers"
internal const val DEFAULT_APP_DISPATCHERS = "DefaultAppDispatchers"
internal const val OBSERVE_EFFECTS = "ObserveEffects"

/**
 * Packages of the test-support modules (`:core:testing`, `:feature:<name>:testing`): test code that
 * lives in `src/main`. Matched exactly, so a `testing` package elsewhere is still production code.
 */
internal const val TEST_SUPPORT_PACKAGE_PATTERN =
    "com\\.alvarorevilla\\.showscout\\.(core|feature\\.[a-z]+)\\.testing(\\..+)?"
internal val testSupportPackage = Regex(TEST_SUPPORT_PACKAGE_PATTERN)

/** MVI types that must each live in their own file (results included). */
internal const val STATE_SUFFIX = "State"
internal const val EVENT_SUFFIX = "Event"
internal const val EFFECT_SUFFIX = "Effect"
internal const val CONTENT_SUFFIX = "Content"
internal const val RESULT_SUFFIX = "Result"
internal val MVI_TYPE_SUFFIXES =
    listOf(STATE_SUFFIX, EVENT_SUFFIX, RESULT_SUFFIX, EFFECT_SUFFIX, CONTENT_SUFFIX)

/**
 * Production sources of every module. Test sources are excluded on purpose:
 * the rules describe the shipped architecture.
 */
internal val productionScope: KoScope
    get() = Konsist.scopeFromProduction()

/** True when the package belongs to the given layer, e.g. `….feature.shows.domain.usecase`. */
internal fun String?.isInLayer(layer: String): Boolean = this?.split('.')?.contains(layer) == true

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
