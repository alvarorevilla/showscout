package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.assertEquals
import org.junit.Test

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
