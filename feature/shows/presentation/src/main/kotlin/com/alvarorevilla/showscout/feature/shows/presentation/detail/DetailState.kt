package com.alvarorevilla.showscout.feature.shows.presentation.detail

internal data class DetailState(
    val content: DetailContent = DetailContent.Starting,
    val isOffline: Boolean = false
)
