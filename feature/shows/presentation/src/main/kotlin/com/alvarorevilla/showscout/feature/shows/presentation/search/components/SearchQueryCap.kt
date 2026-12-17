package com.alvarorevilla.showscout.feature.shows.presentation.search.components

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery

/**
 * Caps the field at [SearchQuery.MAX_LENGTH] by cutting only the inserted range, so the rest of the
 * text and the cursor stay. See decision "Search query limits".
 */
internal object SearchQueryCap : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val excess = length - SearchQuery.MAX_LENGTH
        if (excess <= 0) return
        val inserted = changes.getRange(changes.changeCount - 1)
        if (inserted.length < excess) {
            revertAllChanges()
            return
        }
        var keepEnd = inserted.end - excess
        // Cutting between the two halves of a surrogate pair would leave half of it: drop it whole.
        if (keepEnd > inserted.start && charAt(keepEnd - 1).isHighSurrogate()) keepEnd--
        delete(keepEnd, inserted.end)
    }
}
