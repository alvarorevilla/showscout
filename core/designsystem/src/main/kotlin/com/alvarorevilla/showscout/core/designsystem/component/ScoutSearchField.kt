package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val EMPTY_QUERY = ""
private const val PREVIEW_QUERY = "girls"
private const val PREVIEW_HINT = "Search for a show"

/** Limits shared with the screens that use the field. */
object ScoutSearchFieldDefaults {
    /** Longest query accepted: keeps requests bounded. */
    const val MAX_LENGTH = 100

    /**
     * [query] cut to [MAX_LENGTH] characters, never splitting an emoji (a surrogate pair) at the
     * limit. The field applies it, and so does the ViewModel, the source of truth of the query.
     */
    fun cap(query: String): String {
        val capped = query.take(MAX_LENGTH)
        return if (capped.length < query.length &&
            capped.last().isHighSurrogate()
        ) {
            capped.dropLast(1)
        } else {
            capped
        }
    }
}

/**
 * Search input: single line, capped at [ScoutSearchFieldDefaults.MAX_LENGTH], keyboard Search
 * action (hides the keyboard and calls [onSearch] at once, skipping the screen's debounce) and a
 * labelled clear button shown only when there is text. State is hoisted: the field shows [query].
 * Width is the caller's choice (usually `Modifier.fillMaxWidth()`).
 */
@Composable
fun ScoutSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = { onQueryChange(ScoutSearchFieldDefaults.cap(it)) },
        modifier = modifier,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(ScoutIcons.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onQueryChange(EMPTY_QUERY) }) {
                    Icon(
                        ScoutIcons.Clear,
                        contentDescription = stringResource(R.string.scout_cd_clear_search)
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                keyboard?.hide()
                onSearch()
            }
        ),
        singleLine = true
    )
}

@PreviewLightDark
@Composable
private fun ScoutSearchFieldPreview() = ScoutTheme(dynamicColor = false) {
    ScoutSearchField(query = PREVIEW_QUERY, onQueryChange = {
    }, onSearch = {}, placeholder = PREVIEW_HINT)
}
