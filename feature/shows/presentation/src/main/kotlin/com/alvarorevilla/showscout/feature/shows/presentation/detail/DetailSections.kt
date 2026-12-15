package com.alvarorevilla.showscout.feature.shows.presentation.detail

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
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
    val rows = remember(show, is24Hour) { detailRows(show, is24Hour) }
    if (rows.isEmpty()) return
    Section(title = stringResource(R.string.detail_details), modifier = modifier) {
        rows.forEach { row -> DetailRow(stringResource(row.label), row.value.parts()) }
    }
}

/**
 * The detail rows of [show], in order, only for the values it has: what is shown is decided here,
 * without composition, so it is tested as a plain function; the section only resolves resources.
 * [is24Hour] is the phone's 12/24 h setting for the air time.
 */
internal fun detailRows(show: ShowDetailUiModel, is24Hour: Boolean): List<DetailRowData> =
    listOfNotNull(
        show.status?.let { status -> DetailRowData(R.string.detail_status, status.toValue()) },
        show.premiered?.let { date ->
            DetailRowData(
                R.string.detail_premiered,
                DetailValue.Parts(listOf(mediumDateText(date)))
            )
        },
        show.ended?.let { date ->
            DetailRowData(R.string.detail_ended, DetailValue.Parts(listOf(mediumDateText(date))))
        },
        show.language?.let { language ->
            DetailRowData(R.string.detail_language, DetailValue.Parts(listOf(language)))
        },
        show.runtimeMinutes?.let { minutes ->
            DetailRowData(R.string.detail_runtime, DetailValue.Minutes(minutes))
        },
        scheduleParts(show.scheduleDays, show.airTime, is24Hour)
            .takeIf { parts -> parts.isNotEmpty() }
            ?.let { parts -> DetailRowData(R.string.detail_schedule, DetailValue.Parts(parts)) }
    )

/** One detail row: its [label] and its [value]. */
internal data class DetailRowData(@StringRes val label: Int, val value: DetailValue)

/** A row's value, as far as it is known without resources. */
internal sealed interface DetailValue {
    /** Text ready to show; several parts are shown with a separator ("Sunday · 22:00"). */
    data class Parts(val parts: List<String>) : DetailValue

    /** A string resource (a status the app knows). */
    data class Resource(@StringRes val id: Int) : DetailValue

    /** A runtime, in the plural of minutes. */
    data class Minutes(val count: Int) : DetailValue
}

/** A known status is a resource; one the app does not know, as received, never hidden. */
private fun ShowDetailUiModel.StatusText.toValue(): DetailValue = when (this) {
    is ShowDetailUiModel.StatusText.Resource -> DetailValue.Resource(id)
    is ShowDetailUiModel.StatusText.Received -> DetailValue.Parts(listOf(text))
}

/** The parts to show for this value. */
@Composable
private fun DetailValue.parts(): List<String> = when (this) {
    is DetailValue.Parts -> parts

    is DetailValue.Resource -> listOf(stringResource(id))

    is DetailValue.Minutes -> listOf(
        appPluralStringResource(R.plurals.detail_minutes, count, count)
    )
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
private fun DetailRow(label: String, parts: List<String>, modifier: Modifier = Modifier) {
    val merged = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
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
