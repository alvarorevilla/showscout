package com.alvarorevilla.showscout.feature.shows.presentation.search

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase

/**
 * Mirrors the domain's limit ([SearchShowsUseCase.MAX_QUERY_LENGTH]) in the search field while
 * typing, so the field never shows more than is searched; the use case still caps every request.
 * It does not call [SearchShowsUseCase.cap], which cuts the end of the whole text: only the range
 * just typed or pasted is trimmed, from its end, so the rest of the text and the cursor stay where
 * they were. Same surrogate-pair rule: a character outside the basic plane (most emoji) across the
 * limit is dropped whole, never cut in half. Emoji built from several code points (flags, skin
 * tones, families) may still lose their last parts: grapheme breaking was judged not worth it.
 */
internal object SearchQueryCap : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val excess = length - SearchShowsUseCase.MAX_QUERY_LENGTH
        if (excess <= 0) return
        val inserted = changes.getRange(changes.changeCount - 1)
        if (inserted.length < excess) {
            // Not a single insertion that can absorb the excess: keep the text as it was.
            revertAllChanges()
            return
        }
        var keepEnd = inserted.end - excess
        // Cutting between the two halves of a surrogate pair would leave half of it: drop it whole.
        if (keepEnd > inserted.start && charAt(keepEnd - 1).isHighSurrogate()) keepEnd--
        delete(keepEnd, inserted.end)
    }
}
