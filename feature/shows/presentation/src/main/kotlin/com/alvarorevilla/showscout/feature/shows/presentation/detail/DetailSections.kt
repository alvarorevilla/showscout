package com.alvarorevilla.showscout.feature.shows.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.component.ScoutAsyncImage
import com.alvarorevilla.showscout.core.designsystem.component.ScoutRating
import com.alvarorevilla.showscout.core.designsystem.component.ScoutScaffold
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSkeleton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.component.ScoutText
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTextButton
import com.alvarorevilla.showscout.core.designsystem.component.ScoutTopAppBar
import com.alvarorevilla.showscout.core.designsystem.component.rememberScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.effect.ObserveEffects
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import com.alvarorevilla.showscout.core.ui.state.ScoutError
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.common.localizedGenres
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
internal fun DetailsSection(show: ShowDetailUiModel) {
    val locale = LocalConfiguration.current.locales[0]
    val rows = listOfNotNull(
        show.status?.let { stringResource(R.string.detail_status) to localizedStatus(it) },
        show.premiered?.let { stringResource(R.string.detail_premiered) to it.formatted(locale) },
        show.ended?.let { stringResource(R.string.detail_ended) to it.formatted(locale) },
        show.language?.let {
            stringResource(R.string.detail_language) to
                localizedLanguage(it, locale)
        },
        show.runtimeMinutes?.let {
            stringResource(R.string.detail_runtime) to
                pluralStringResource(R.plurals.detail_minutes, it, it)
        },
        show.schedule?.formatted(locale)?.let { stringResource(R.string.detail_schedule) to it }
    )
    if (rows.isEmpty()) return
    Section(title = stringResource(R.string.detail_details)) {
        rows.forEach { (label, value) -> DetailRow(label, value) }
    }
}

@Composable
internal fun Links(show: ShowDetailUiModel, onLinkError: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val links = listOfNotNull(
        show.officialSite?.let { stringResource(R.string.detail_official_site) to it },
        show.imdbUrl?.let { stringResource(R.string.detail_imdb) to it }
    )
    if (links.isEmpty()) return
    // Wraps to a second line when the labels do not fit (large text, long translations).
    FlowRow {
        links.forEach { (label, url) ->
            ScoutTextButton(
                text = label,
                onClick = {
                    // openUri throws when no app can open the link: report it instead of crashing.
                    try {
                        uriHandler.openUri(url)
                    } catch (_: IllegalArgumentException) {
                        onLinkError()
                    }
                }
            )
        }
    }
}

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SectionLineSpacing)) {
        ScoutText(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = ScoutTheme.typography.titleMedium
        )
        content()
    }
}

/**
 * Read by TalkBack as one item: "Premiered, Apr 15, 2012". Label beside the value; with large
 * text (font scale ≥ 1.5) the fixed label column would break words ("Premiere-d"), so the label
 * goes above the value instead (found on the phone at 200 %).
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
