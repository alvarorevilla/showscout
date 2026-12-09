package com.alvarorevilla.showscout.feature.settings.domain.model

/**
 * The app's preferences. [darkTheme] is `null` until the user picks one: the app then follows the
 * system setting. No language: the app follows the phone's (owner decision, #64: TVMaze has English
 * summaries only, so an in-app language switch would translate little).
 */
data class AppSettings(val darkTheme: Boolean?)
