package com.alvarorevilla.showscout.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.alvarorevilla.showscout.core.designsystem.R

/**
 * The icons the app uses: Material Symbols (Outlined) imported as vector drawables, as Google
 * recommends now that the Compose icons library is no longer maintained (owner decision). Only the
 * icons in use are included; features never reference drawables directly.
 */
object ScoutIcons {
    val Search: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_search)
    val Clear: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_close)
    val Back: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_arrow_back)

    /** Network errors. */
    val Offline: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_wifi_off)

    /** Any other error. */
    val Error: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_error)

    /** A search without results. */
    val NoResults: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_search_off)

    /** Rating (filled variant: it sits next to a number). */
    val Star: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_star)

    /** Poster placeholder: no image, or still loading. */
    val Poster: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_live_tv)

    /** Poster that failed to load. */
    val BrokenImage: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_broken_image)

    /** Light theme shown (the theme switch shows the current theme). */
    val LightMode: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_light_mode)

    /** Dark theme shown. */
    val DarkMode: ImageVector
        @Composable get() = ImageVector.vectorResource(R.drawable.scout_ic_dark_mode)

    /** Every icon, so the screenshot test of the set catches a wrong or missing drawable. */
    internal val all: List<@Composable () -> ImageVector> = listOf(
        { Search }, { Clear }, { Back }, { Offline }, { Error },
        { NoResults }, { Star }, { Poster }, { BrokenImage }, { LightMode }, { DarkMode }
    )
}
