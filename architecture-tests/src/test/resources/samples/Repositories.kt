// Konsist sample for InheritanceRulesTest: one repository with the base, one with its port only,
// and a lookalike of the exempt settings repository in another package, which the rule must cover.
package com.alvarorevilla.showscout.feature.sample.data.repository

internal class WithBaseRepositoryImpl :
    BaseRepository(),
    WithBaseRepository

internal class WithoutBaseRepositoryImpl : WithoutBaseRepository

internal class SettingsRepositoryImpl : WithoutBaseRepository
