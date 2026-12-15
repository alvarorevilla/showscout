package com.alvarorevilla.showscout.core.designsystem.locale

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * The app's resources resolved with [AppLocale]; the rest of the configuration (font scale, night
 * mode, screen) is the phone's. Strings with a number go through it: the plural category and the
 * digits of `%d` come from the resources' locale, so on a phone in Russian "51 minutes" would read
 * "51 minute" and on a phone in Arabic the digits would not be Latin. *Rejected:* overriding the
 * activity's locale, because `DateFormat.is24HourFormat` reads that context and the air time must
 * keep following the phone's 12/24 h setting.
 */
@Composable
internal fun appResources(): Resources {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) {
        val english = Configuration(configuration).apply { setLocale(AppLocale) }
        context.createConfigurationContext(english).resources
    }
}

/** `pluralStringResource` with [appResources]: English plural rules and digits on any phone. */
@Composable
public fun appPluralStringResource(
    @PluralsRes id: Int,
    count: Int,
    vararg formatArgs: Any
): String = appResources().getQuantityString(id, count, *formatArgs)
