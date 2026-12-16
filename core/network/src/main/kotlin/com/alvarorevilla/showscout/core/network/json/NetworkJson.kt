package com.alvarorevilla.showscout.core.network.json

import kotlinx.serialization.json.Json

/** The app's JSON setup; public so the `:feature:shows:data` tests decode as the app does. */
val NetworkJson: Json = Json { ignoreUnknownKeys = true }
