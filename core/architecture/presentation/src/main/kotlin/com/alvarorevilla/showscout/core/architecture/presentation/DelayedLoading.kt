package com.alvarorevilla.showscout.core.architecture.presentation

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * How long work may take before the screen shows its loading skeleton. Faster answers (a cache
 * hit) render directly, without a one-frame skeleton flash.
 */
const val LOADING_DELAY_MS = 150L

/**
 * Runs [block] and calls [onLoading] only if it takes longer than [LOADING_DELAY_MS]; the pending
 * call is cancelled as soon as [block] ends or is cancelled, so loading never appears late. Shared
 * by every screen that loads data.
 */
suspend fun <T> withDelayedLoading(onLoading: suspend () -> Unit, block: suspend () -> T): T =
    coroutineScope {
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
