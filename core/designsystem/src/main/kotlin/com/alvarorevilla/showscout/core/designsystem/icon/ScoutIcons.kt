package com.alvarorevilla.showscout.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.alvarorevilla.showscout.core.designsystem.R

/** The app's Material Symbols, imported as vector drawables. See decision "Icons". */
object ScoutIcons {
    internal val Search: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_search)
    internal val Clear: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_close)
    internal val Back: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_arrow_back)

    /** A network error while offline. */
    val Offline: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_wifi_off)

    val Error: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_error)

    val NoResults: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_search_off)

    /** Filled: it sits next to a number. */
    internal val Star: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_star)

    internal val Poster: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_live_tv)

    internal val BrokenImage: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_broken_image)
}
