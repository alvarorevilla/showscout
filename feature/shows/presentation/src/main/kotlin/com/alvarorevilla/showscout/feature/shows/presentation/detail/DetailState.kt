package com.alvarorevilla.showscout.feature.shows.presentation.detail

/** Render model of the detail screen, produced only by `DetailViewModel.reduce`. */
data class DetailState(val content: DetailContent = DetailContent.Starting)
