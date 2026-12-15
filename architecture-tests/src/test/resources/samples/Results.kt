// Konsist sample for VisibilityRulesTest: an internal result and one left public.
package com.alvarorevilla.showscout.feature.sample.presentation

internal sealed interface InternalResult {
    data object Loaded : InternalResult
}

sealed interface PublicResult
