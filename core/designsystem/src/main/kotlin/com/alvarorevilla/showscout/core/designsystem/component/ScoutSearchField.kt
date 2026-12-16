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
 * A search field over [state]: keyboard Search calls [onSearch] at once; Clear shows with text. The
 * placeholder is also the hint, so TalkBack names the field once it holds text.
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
