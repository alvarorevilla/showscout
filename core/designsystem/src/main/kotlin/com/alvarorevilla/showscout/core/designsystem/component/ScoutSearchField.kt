package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hintText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.icon.ScoutIcons
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme

private const val PREVIEW_QUERY = "from"
private const val PREVIEW_HINT = "Search for a show"

/**
 * Search input: single line, keyboard Search action (hides the keyboard and calls [onSearch] at
 * once, skipping the screen's debounce) and a labeled clear button shown only when there is text.
 * The text is the state-based [state] (Google's text-field guidance: a field fed from a `StateFlow`
 * can lose characters or move the cursor); [inputTransformation] can reject or cap what is typed.
 * Width is the caller's choice (usually `Modifier.fillMaxWidth()`).
 *
 * Accessibility: the placeholder is also the field's hint text, so TalkBack still names the field
 * once it holds text and the placeholder is gone (it reads the text, then the hint); the text stays
 * the field's value. Clear moves the focus to the field, as the button disappears with the text.
 * *Rejected:* a content description, which can replace the typed text in what TalkBack reads; a
 * visible label, which changes the design.
 */
@Composable
public fun ScoutSearchField(
    state: TextFieldState,
    onSearch: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTransformation: InputTransformation? = null
) {
    val keyboard = LocalSoftwareKeyboardController.current
    // Recomposes the field only when emptiness changes, not on every typed character.
    val isEmpty by remember(state) { derivedStateOf { state.text.isEmpty() } }
    val focusRequester = remember { FocusRequester() }
    OutlinedTextField(
        state = state,
        modifier = modifier
            .focusRequester(focusRequester)
            .semantics { hintText = placeholder },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(ScoutIcons.Search, contentDescription = null) },
        trailingIcon = if (isEmpty) {
            null
        } else {
            {
                ScoutIconButton(
                    icon = ScoutIcons.Clear,
                    contentDescription = stringResource(R.string.scout_clear_search),
                    onClick = {
                        state.clearText()
                        focusRequester.requestFocus()
                    }
                )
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
