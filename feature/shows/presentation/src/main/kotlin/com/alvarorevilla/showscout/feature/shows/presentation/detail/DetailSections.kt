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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alvarorevilla.showscout.core.designsystem.component.ScoutLinkButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSectionTitle
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.localizedLanguage
import com.alvarorevilla.showscout.feature.shows.presentation.common.localizedStatus

// The sections below the header: summary, details and links. The header and its skeleton live in
// DetailScreen.kt because they share sizes.
private val SectionLineSpacing = 4.dp
private val LabelWidth = 112.dp

/** From this font scale the label column no longer fits its words. */
private const val LARGE_FONT_SCALE = 1.5f

/** Label/value rows; a missing value hides its row, never "null" or an empty label. */
@Composable
internal fun DetailsSection(show: ShowDetailUiModel, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    // The phone's 12/24 h setting, read when the section is composed.
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    // Scans every installed locale: once per language shown, not on each recomposition.
    val language = show.language?.let { remember(it, locale) { localizedLanguage(it, locale) } }
    val rows = listOfNotNull(
        show.status?.let { stringResource(R.string.detail_status) to localizedStatus(it) },
        show.premiered?.let { stringResource(R.string.detail_premiered) to it.formatted(locale) },
        show.ended?.let { stringResource(R.string.detail_ended) to it.formatted(locale) },
        language?.let { stringResource(R.string.detail_language) to it },
        show.runtimeMinutes?.let {
            stringResource(R.string.detail_runtime) to
                pluralStringResource(R.plurals.detail_minutes, it, it)
        },
        remember(show.scheduleDays, show.airTime, locale, is24Hour) {
            formattedSchedule(show.scheduleDays, show.airTime, locale, is24Hour)
        }?.let { stringResource(R.string.detail_schedule) to it }
    )
    if (rows.isEmpty()) return
    Section(title = stringResource(R.string.detail_details), modifier = modifier) {
        rows.forEach { (label, value) -> DetailRow(label, value) }
    }
}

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
    // Wraps to a second line when the labels do not fit (large text, long translations).
    FlowRow(modifier) {
        links.forEach { (label, url) ->
            ScoutLinkButton(text = label, url = url, onLinkError = onLinkError)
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
private fun DetailRow(label: String, value: String) {
    val merged = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
        Column(merged) {
            DetailText(label, secondary = true)
            DetailText(value)
        }
    } else {
        Row(merged) {
            Box(Modifier.width(LabelWidth)) { DetailText(label, secondary = true) }
            DetailText(value)
        }
    }
}

/** Body text; [secondary] dims it for supporting information (years, network, labels). */
@Composable
internal fun DetailText(text: String, secondary: Boolean = false) = ScoutText(
    text = text,
    style = ScoutTheme.typography.bodyMedium,
    color = if (secondary) ScoutTheme.colors.onSurfaceVariant else Color.Unspecified
)
