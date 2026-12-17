package com.alvarorevilla.showscout.core.architecture.presentation.connectivity

/** What a screen's content means for [retryWhenOnline]. See decision "Back-online retry". */
internal sealed interface ContentStatus {
    data object WaitingForNetwork : ContentStatus

    /** A load in flight; [load] identifies it by `equals`, so another load drops its retry. */
    data class Loading(val load: Any) : ContentStatus

    data object Settled : ContentStatus
}
