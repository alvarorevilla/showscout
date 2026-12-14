package com.alvarorevilla.showscout.core.common.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Device connectivity as a stream. ViewModels use it to retry automatically after a network
 * failure. Same shape as Now in Android's `NetworkMonitor`; pure Kotlin so presentation can depend
 * on it without Android networking classes. Android implementation: `:core:network`.
 */
interface NetworkMonitor {
    /** `true` while the device has a validated internet connection; emits only on changes. */
    val isOnline: Flow<Boolean>
}

/**
 * Emits each time the device comes back online. The monitor's first value is the current state,
 * not a reconnection: reacting to it would repeat a request that just failed while the device was
 * already online. Shared by every screen with automatic retry.
 */
fun NetworkMonitor.reconnections(): Flow<Unit> = isOnline
    .drop(1)
    .filter { online -> online }
    .map { }

/**
 * Automatic retry while a screen is observed, whenever [shouldRetry] says the visible error waits
 * for the network:
 * - on every reconnection;
 * - immediately, once, when the user is [returning] to the screen and the device is online: a
 *   reconnection that happened while nobody observed the screen was missed.
 *
 * Not on the first observation: an error that happened while online must not be repeated just
 * because the screen appeared. Best effort: a reconnection in the instant between reading the
 * current state and subscribing is missed; the Retry button still covers it.
 */
suspend fun NetworkMonitor.retryWhenOnline(
    returning: Boolean,
    shouldRetry: () -> Boolean,
    retry: () -> Unit
) {
    if (returning && isOnline.first() && shouldRetry()) retry()
    reconnections().collect { if (shouldRetry()) retry() }
}
