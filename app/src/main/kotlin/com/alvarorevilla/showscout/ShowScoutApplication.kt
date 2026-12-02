package com.alvarorevilla.showscout

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Root of the Hilt dependency graph. Holds no logic. */
@HiltAndroidApp
class ShowScoutApplication : Application()
