package com.alvarorevilla.showscout.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * The system Back of the host: pops a screen but never the last one. During an exit transition
 * the system back handler can still fire after a screen's own back already popped it; popping
 * again would empty the stack, which NavDisplay rejects with a crash (found on the phone).
 */
internal fun NavBackStack<NavKey>.popUnlessRoot() {
    if (size > 1) removeLastOrNull()
}
