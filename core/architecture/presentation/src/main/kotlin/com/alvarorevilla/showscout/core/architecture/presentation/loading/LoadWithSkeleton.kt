package com.alvarorevilla.showscout.core.architecture.presentation.loading

import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.result.fold
import com.alvarorevilla.showscout.core.architecture.domain.result.onSuccess
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/**
 * How long a load may take before its skeleton shows, so a cache hit never flashes one. Public for
 * the ViewModel tests of `:feature:shows:presentation`. See decision "Visibility for tests".
 */
const val LOADING_DELAY_MS: Long = 150L

/** Runs [block], calling [onLoading] only if it outlasts [LOADING_DELAY_MS]. */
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
 * Every screen's load as a cold flow of its results: [loading] only after [LOADING_DELAY_MS], then
 * the outcome, once the images it shows first are preloaded. See decision "Shared behavior".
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
            imagesOf(value).takeIf { it.isNotEmpty() }?.let { urls -> preload(urls) }
        }
    }
    send(outcome.fold(onSuccess = onSuccess, onFailure = onFailure))
}
