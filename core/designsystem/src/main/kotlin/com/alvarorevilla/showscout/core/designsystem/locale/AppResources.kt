package com.alvarorevilla.showscout.core.designsystem.locale

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/** The phone's resources with [AppLocale] as their locale. */
@Composable
private fun appResources(): Resources {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) {
        val english = Configuration(configuration).apply { setLocale(AppLocale) }
        context.createConfigurationContext(english).resources
    }
}

/** `pluralStringResource` with [appResources]: English plural rules and digits on any phone. */
@Composable
fun appPluralStringResource(@PluralsRes id: Int, count: Int, vararg formatArgs: Any): String =
    appResources().getQuantityString(id, count, *formatArgs)
