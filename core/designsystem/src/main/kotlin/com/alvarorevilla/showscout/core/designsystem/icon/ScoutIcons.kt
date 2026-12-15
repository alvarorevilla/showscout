package com.alvarorevilla.showscout.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.alvarorevilla.showscout.core.designsystem.R

/**
 * The icons the app uses: Material Symbols (Outlined) imported as vector drawables, as Google
 * recommends now that the Compose icons library is no longer maintained. Only the
 * icons in use are included; features never reference drawables directly.
 */
public object ScoutIcons {
    internal val Search: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_search)
    internal val Clear: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_close)
    internal val Back: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_arrow_back)

    /** Network errors. */
    public val Offline: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_wifi_off)

    /** Any other error. */
    public val Error: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_error)

    /** A search without results. */
    public val NoResults: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_search_off)

    /** Rating (filled variant: it sits next to a number). */
    internal val Star: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_star)

    /** Poster placeholder: no image, or still loading. */
    internal val Poster: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_live_tv)

    /** Poster that failed to load. */
    internal val BrokenImage: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_broken_image)

    /** Light theme shown (the theme switch shows the current theme). */
    public val LightMode: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_light_mode)

    /** Dark theme shown. */
    public val DarkMode: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_dark_mode)
}
