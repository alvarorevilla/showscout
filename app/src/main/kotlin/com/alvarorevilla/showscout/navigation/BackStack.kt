package com.alvarorevilla.showscout.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/** The host's system Back: never pops the last screen, which would crash NavDisplay. */
internal fun NavBackStack<NavKey>.popUnlessRoot() {
    if (size > 1) removeLastOrNull()
}
