package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase

/**
 * Caps the search field while typing at the domain's limit ([SearchShowsUseCase.cap]): 100
 * characters, an emoji across the limit dropped whole, never cut in half. Applied by the field
 * itself, so the text never holds more than the search accepts.
 */
internal object SearchQueryCap : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val text = asCharSequence().toString()
        val capped = SearchShowsUseCase.cap(text)
        if (capped.length != text.length) replace(0, length, capped)
    }
}
