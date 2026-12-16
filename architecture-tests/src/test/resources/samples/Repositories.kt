// Konsist sample for InheritanceRulesTest: one repository with the base, one with its port only.
package com.alvarorevilla.showscout.feature.sample.data.repository

internal class WithBaseRepositoryImpl :
    BaseRepository(),
    WithBaseRepository

internal class WithoutBaseRepositoryImpl : WithoutBaseRepository
