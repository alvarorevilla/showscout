// Konsist sample for VisibilityRulesTest: an internal result, a private one and one left public.
package com.alvarorevilla.showscout.feature.sample.presentation

internal sealed interface InternalResult {
    data object Loaded : InternalResult
}

private sealed interface PrivateResult

sealed interface PublicResult
