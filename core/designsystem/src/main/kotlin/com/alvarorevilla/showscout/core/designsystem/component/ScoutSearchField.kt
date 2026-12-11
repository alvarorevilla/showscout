package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_QUERY = "from"
private const val PREVIEW_HINT = "Search for a show"

/**
 * Search input: single line, keyboard Search action (hides the keyboard and calls [onSearch] at
 * once, skipping the screen's debounce) and a labelled clear button shown only when there is text.
 * The text is the state-based [state] (Google's text-field guidance: a field fed from a `StateFlow`
 * can lose characters or move the cursor); [inputTransformation] can reject or cap what is typed.
 * Width is the caller's choice (usually `Modifier.fillMaxWidth()`).
 */
@Composable
fun ScoutSearchField(
    state: TextFieldState,
    onSearch: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTransformation: InputTransformation? = null
) {
    val keyboard = LocalSoftwareKeyboardController.current
    // Recomposes the field only when emptiness changes, not on every typed character.
    val isEmpty by remember(state) { derivedStateOf { state.text.isEmpty() } }
    OutlinedTextField(
        state = state,
        modifier = modifier,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(ScoutIcons.Search, contentDescription = null) },
        trailingIcon = if (isEmpty) {
            null
        } else {
            {
                IconButton(onClick = { state.clearText() }) {
                    Icon(
                        ScoutIcons.Clear,
                        contentDescription = stringResource(R.string.scout_cd_clear_search)
                    )
                }
            }
        },
        inputTransformation = inputTransformation,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = {
            keyboard?.hide()
            onSearch()
        },
        lineLimits = TextFieldLineLimits.SingleLine
    )
}

@PreviewLightDark
@Composable
private fun ScoutSearchFieldPreview() = ScoutTheme {
    ScoutSearchField(TextFieldState(PREVIEW_QUERY), onSearch = {}, placeholder = PREVIEW_HINT)
}
