package com.alvarorevilla.showscout.core.network.json

import kotlinx.serialization.json.Json

/**
 * The one JSON configuration of the app: unknown fields are ignored, because the public API returns
 * far more than the app reads. Provided to Retrofit by `NetworkModule` and read by the data tests,
 * so the tests decode exactly as the app does.
 */
public val NetworkJson: Json = Json { ignoreUnknownKeys = true }
