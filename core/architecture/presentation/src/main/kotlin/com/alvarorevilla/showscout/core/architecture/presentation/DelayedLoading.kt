package com.alvarorevilla.showscout.core.architecture.presentation

import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.result.fold
import com.alvarorevilla.showscout.core.architecture.domain.result.onSuccess
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/**
 * How long work may take before the screen shows its loading skeleton. Faster answers (a cache
 * hit) render directly, without a one-frame skeleton flash. Public: the ViewModel tests of
 * `:feature:shows:presentation` wait across it (decision "Visibility for tests"). *Rejected:* a
 * copy of the value in those tests (it would drift from the one the screens use).
 */
const val LOADING_DELAY_MS: Long = 150L

/**
 * Runs [block] and calls [onLoading] only if it takes longer than [LOADING_DELAY_MS]; the pending
 * call is cancelled as soon as [block] ends or is cancelled, so loading never appears late.
 * Internal: screens load through [loadWithSkeleton], its only caller.
 */
internal suspend fun <T> withDelayedLoading(
    onLoading: suspend () -> Unit,
    block: suspend () -> T
): T = coroutineScope {
    val loading = launch {
        delay(LOADING_DELAY_MS)
        onLoading()
    }
    try {
        block()
    } finally {
        loading.cancel()
    }
}

/**
 * A screen's load, the one way every screen loads, as a cold flow so a newer load can cancel it:
 * [request], and on success the images it shows first ([imagesOf]), so the skeleton gives way to a
 * complete screen instead of images popping in. [loading] is emitted only if both take longer than
 * [LOADING_DELAY_MS]; then the outcome folded into the screen's result: [onSuccess] or [onFailure].
 * Errors arrive as `Outcome.Failure`: nothing is caught, so a cancellation (a newer load) stops it
 * at once. *Rejected:* each ViewModel writing the same delayed loading, preload, fold and
 * `channelFlow` wrapper, copies that would drift apart (one preloading before the fold, the other
 * after a guard).
 */
fun <T, E, R> ImagePreloader.loadWithSkeleton(
    request: suspend () -> Outcome<T, E>,
    imagesOf: (T) -> List<String>,
    loading: R,
    onSuccess: (T) -> R,
    onFailure: (E) -> R
): Flow<R> = channelFlow {
    val outcome = withDelayedLoading(onLoading = { send(loading) }) {
        request().onSuccess { value ->
            // Nothing to wait for without images (a show with no poster): no preload call at all.
            imagesOf(value).takeIf { it.isNotEmpty() }?.let { urls -> preload(urls) }
        }
    }
    send(outcome.fold(onSuccess = onSuccess, onFailure = onFailure))
}
