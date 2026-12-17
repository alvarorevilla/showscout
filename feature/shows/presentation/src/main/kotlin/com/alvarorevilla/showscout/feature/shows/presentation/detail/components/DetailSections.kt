package com.alvarorevilla.showscout.feature.shows.presentation.detail.components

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
import com.alvarorevilla.showscout.feature.shows.presentation.common.LARGE_FONT_SCALE
import com.alvarorevilla.showscout.feature.shows.presentation.common.PART_SEPARATOR
import com.alvarorevilla.showscout.feature.shows.presentation.common.readAsParts
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.ShowDetailUiModel
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.mediumDateText
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.scheduleParts

private val SectionLineSpacing = 4.dp
private val LabelWidth = 112.dp

private val LinkSpacing = 12.dp

@Composable
internal fun DetailsSection(show: ShowDetailUiModel, modifier: Modifier = Modifier) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val rows = remember(show, is24Hour) { detailRows(show, is24Hour) }
    if (rows.isEmpty()) return
    Section(title = stringResource(R.string.detail_details), modifier = modifier) {
        rows.forEach { row -> DetailRow(stringResource(row.label), row.value.parts()) }
    }
}

/** The rows [show] has values for, decided without composition so it is a plain test. */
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

internal data class DetailRowData(@StringRes val label: Int, val value: DetailValue)

/** A row's value, as far as it is known without resources. */
internal sealed interface DetailValue {
    data class Parts(val parts: List<String>) : DetailValue

    data class Resource(@StringRes val id: Int) : DetailValue

    data class Minutes(val count: Int) : DetailValue
}

private fun ShowDetailUiModel.StatusText.toValue(): DetailValue = when (this) {
    is ShowDetailUiModel.StatusText.Resource -> DetailValue.Resource(id)
    is ShowDetailUiModel.StatusText.Received -> DetailValue.Parts(listOf(text))
}

@Composable
private fun DetailValue.parts(): List<String> = when (this) {
    is DetailValue.Parts -> parts

    is DetailValue.Resource -> listOf(stringResource(id))

    is DetailValue.Minutes -> listOf(
        appPluralStringResource(R.plurals.detail_minutes, count, count)
    )
}

/**
 * The first link starts where the header's text starts. See decision "Detail links in the
 * header".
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

/** One TalkBack item; from [LARGE_FONT_SCALE] the label goes above, so no word breaks. */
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

/** [secondary] dims supporting text (years, network, labels). */
@Composable
internal fun DetailText(text: String, modifier: Modifier = Modifier, secondary: Boolean = false) =
    ScoutText(
        text = text,
        modifier = modifier,
        style = ScoutTheme.typography.bodyMedium,
        color = if (secondary) ScoutTheme.colors.onSurfaceVariant else Color.Unspecified
    )
