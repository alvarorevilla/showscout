package com.alvarorevilla.showscout.core.common.coroutines

import javax.inject.Qualifier

/**
 * The app-wide `CoroutineScope`: lives as long as the process, for work shared by every screen
 * (the network monitor's single callback). Never for screen work, which runs in `viewModelScope`
 * and is cancelled with its screen. Provided in `:app`.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
public annotation class ApplicationScope
