package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.locale.AppLocale
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val RATING_FORMAT = "%.1f"
private const val PREVIEW_RATING = 7.8
private val StarSize = 16.dp
private val Spacing = 4.dp

/**
 * A show's rating: star + value with one decimal in [AppLocale] ("8.0" on any phone), read by
 * TalkBack as "Rating 8.0 out of 10" instead of a bare number. Used by the result row and the detail, so it
 * lives here: a component used in two places belongs to the design system, so it has one look and
 * one accessibility label everywhere.
 */
@Composable
fun ScoutRating(
    rating: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = ScoutTheme.typography.bodySmall
) {
    // Formatted once per rating, not on every recomposition.
    val text = remember(rating) { String.format(AppLocale, RATING_FORMAT, rating) }
    val label = stringResource(R.string.scout_rating, text)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(Spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScoutIcon(
            ScoutIcons.Star,
            contentDescription = null,
            Modifier.size(StarSize),
            tint = ScoutTheme.colors.primary
        )
        ScoutText(text = text, style = style)
    }
}

@PreviewLightDark
@Composable
private fun ScoutRatingPreview() = ScoutTheme { ScoutRating(PREVIEW_RATING) }
