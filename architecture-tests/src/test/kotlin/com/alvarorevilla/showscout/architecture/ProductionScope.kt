package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration

internal const val ROOT_PACKAGE = "com.alvarorevilla.showscout"

internal const val FEATURE_PACKAGE = "$ROOT_PACKAGE.feature"

internal const val CORE_PACKAGE = "$ROOT_PACKAGE.core"

internal const val CORE_UI_PACKAGE = "$CORE_PACKAGE.ui"

internal const val CORE_DESIGN_SYSTEM_PACKAGE = "$CORE_PACKAGE.designsystem"

internal const val DOMAIN_LAYER = "domain"
internal const val DATA_LAYER = "data"
internal const val PRESENTATION_LAYER = "presentation"

/** Android framework and Compose UI packages, forbidden in domain. */
internal const val ANDROID_PACKAGE = "android."
internal const val COMPOSE_PACKAGE = "androidx.compose"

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

internal const val MODEL_PACKAGE = "model"

internal const val REPOSITORY_PACKAGE = "repository"

internal const val PACKAGE_SEPARATOR = '.'

private const val IDENTIFIER_PATTERN = "\\w+"
internal val identifier = Regex(IDENTIFIER_PATTERN)

/** Coroutine dispatchers: only these two production files (and test support) may reference them. */
internal const val DEFAULT_APP_DISPATCHERS = "DefaultAppDispatchers"
internal const val OBSERVE_EFFECTS = "ObserveEffects"

/** Packages of the test-support modules (`core.testing`, `feature.x.testing`), matched exactly. */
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

/** Production sources of every module: the rules describe the shipped architecture. */
internal val productionScope: KoScope
    get() = Konsist.scopeFromProduction()

internal fun String?.isInLayer(layer: String): Boolean =
    this?.split(PACKAGE_SEPARATOR)?.contains(layer) == true

/** True when this package is [root] or one of its subpackages (`core.ui`, not `core.uikit`). */
internal fun String?.isInPackage(root: String): Boolean =
    this == root || this?.startsWith(root + PACKAGE_SEPARATOR) == true

internal fun String.isOwnLayerImport(layer: String): Boolean =
    startsWith(ROOT_PACKAGE) && isInLayer(layer)

private const val TYPE_ARGUMENTS_START = '<'

/** Ignores type arguments: Konsist names the parent `UseCase<String, Int>`, not `UseCase`. */
internal fun KoClassDeclaration.hasParentNamed(name: String): Boolean =
    parents().any { parent -> parent.name.substringBefore(TYPE_ARGUMENTS_START).trim() == name }
