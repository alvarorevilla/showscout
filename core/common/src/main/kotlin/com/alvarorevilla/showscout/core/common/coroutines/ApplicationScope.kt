package com.alvarorevilla.showscout.core.common.coroutines

import javax.inject.Qualifier

/** The process-wide scope, for work all screens share (the network monitor), never screen work. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
