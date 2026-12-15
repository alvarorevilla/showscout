package com.alvarorevilla.showscout.feature.shows.presentation.detail

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutLinkButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutLinkButtonDefaults
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSectionTitle
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.locale.appPluralStringResource
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.common.readAsParts

// The sections below the header (summary, details) and the header's links. The header and its
// skeleton live in DetailScreen.kt because they share sizes.
private val SectionLineSpacing = 4.dp
private val LabelWidth = 112.dp

/** Between two links: with the end padding of the first, the gap a pair of text buttons has. */
private val LinkSpacing = 12.dp

/** From this font scale the label column no longer fits its words. */
private const val LARGE_FONT_SCALE = 1.5f

/**
 * Label/value rows; a missing value hides its row, never "null" or an empty label. A value is one
 * or more parts: the schedule shows "Sunday · 22:00" and is read without the mark.
 */
@Composable
internal fun DetailsSection(show: ShowDetailUiModel, modifier: Modifier = Modifier) {
    // The phone's 12/24 h setting, read when the section is composed.
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val schedule = remember(show.scheduleDays, show.airTime, is24Hour) {
        scheduleParts(show.scheduleDays, show.airTime, is24Hour)
    }
    val rows = listOfNotNull(
        show.status?.let { stringResource(R.string.detail_status) to listOf(statusText(it)) },
        show.premiered?.let { stringResource(R.string.detail_premiered) to listOf(it.formatted()) },
        show.ended?.let { stringResource(R.string.detail_ended) to listOf(it.formatted()) },
        show.language?.let { stringResource(R.string.detail_language) to listOf(it) },
        show.runtimeMinutes?.let {
            stringResource(R.string.detail_runtime) to
                listOf(appPluralStringResource(R.plurals.detail_minutes, it, it))
        },
        schedule.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.detail_schedule) to it }
    )
    if (rows.isEmpty()) return
    Section(title = stringResource(R.string.detail_details), modifier = modifier) {
        rows.forEach { (label, parts) -> DetailRow(label, parts) }
    }
}

/**
 * The official site and IMDb, in the header under the genres. The first link has no padding before
 * its text, so it starts where the header's text starts; each keeps a 48 dp touch target.
 */
@Composable
internal fun Links(
    show: ShowDetailUiModel,
    onLinkError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val links = listOfNotNull(
        show.officialSite?.let { stringResource(R.string.detail_official_site) to it },
        show.imdbUrl?.let { stringResource(R.string.detail_imdb) to it }
    )
    if (links.isEmpty()) return
    // Wraps to a second line when the labels do not fit (large text, narrow screens).
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(LinkSpacing)) {
        links.forEach { (label, url) ->
            ScoutLinkButton(
                text = label,
                url = url,
                onLinkError = onLinkError,
                contentPadding = ScoutLinkButtonDefaults.StartAlignedContentPadding
            )
        }
    }
}

@Composable
internal fun Section(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SectionLineSpacing)) {
        ScoutSectionTitle(title)
        content()
    }
}

/**
 * Read by TalkBack as one item: "Premiered, Feb 20, 2022". Label beside the value; with large
 * text (font scale ≥ 1.5) the fixed label column would break words ("Premiere-d", as it does at
 * 200 %), so the label goes above the value instead.
 */
@Composable
private fun DetailRow(label: String, parts: List<String>) {
    val merged = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
    val value = parts.joinToString(PART_SEPARATOR)
    val spoken = Modifier.readAsParts(parts)
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
        Column(merged) {
            DetailText(label, secondary = true)
            DetailText(value, spoken)
        }
    } else {
        Row(merged) {
            Box(Modifier.width(LabelWidth)) { DetailText(label, secondary = true) }
            DetailText(value, spoken)
        }
    }
}

/** Body text; [secondary] dims it for supporting information (years, network, labels). */
@Composable
internal fun DetailText(text: String, modifier: Modifier = Modifier, secondary: Boolean = false) =
    ScoutText(
        text = text,
        modifier = modifier,
        style = ScoutTheme.typography.bodyMedium,
        color = if (secondary) ScoutTheme.colors.onSurfaceVariant else Color.Unspecified
    )

/**
 * "To be determined" for `ToBeDetermined`; a status the app does not know as received, never
 * hidden. Lives with its only caller, so `common` does not depend on the detail's model.
 */
@Composable
private fun statusText(status: ShowDetailUiModel.StatusText): String = when (status) {
    is ShowDetailUiModel.StatusText.Resource -> stringResource(status.id)
    is ShowDetailUiModel.StatusText.Received -> status.text
}
