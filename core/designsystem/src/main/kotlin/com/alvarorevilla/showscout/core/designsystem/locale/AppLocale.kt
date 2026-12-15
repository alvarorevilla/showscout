package com.alvarorevilla.showscout.core.designsystem.locale

import java.util.Locale

/**
 * The one locale every date, day name, time and number on screen is formatted with. The app's text
 * is English only (TVMaze content is English), so its values are English too. The hour cycle is
 * not part of it: the air time still follows the phone's 12/24 h setting. *Rejected:* the phone's
 * locale, which would mix "20 feb 2022" or "8,0" into English screens on a phone in Spanish.
 */
val AppLocale: Locale = Locale.US
