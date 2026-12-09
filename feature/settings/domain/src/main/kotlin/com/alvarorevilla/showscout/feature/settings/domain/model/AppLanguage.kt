package com.alvarorevilla.showscout.feature.settings.domain.model

private const val ENGLISH_TAG = "en"
private const val SPANISH_TAG = "es"
private const val REGION_SEPARATOR = '-'
private const val TAG_SEPARATOR = ','

/** The languages the app is translated into; [tag] is the BCP 47 language. */
enum class AppLanguage(val tag: String) {
    English(ENGLISH_TAG),
    Spanish(SPANISH_TAG);

    /** The language the switch changes to. */
    fun other(): AppLanguage = if (this == English) Spanish else English

    companion object {
        /**
         * The language the app shows: the app's own choice ([appTags], empty when it follows the
         * phone) or else the phone's ([phoneLanguage]). Any Spanish ("es", "es-MX") is Spanish;
         * anything else is English, the app's default resources.
         */
        fun resolve(appTags: String, phoneLanguage: String): AppLanguage =
            fromLanguage(appTags.substringBefore(TAG_SEPARATOR).ifEmpty { phoneLanguage })

        /** The app language for a language tag or code ("es", "es-MX", "en"): Spanish or else English. */
        fun fromLanguage(language: String): AppLanguage = if (language.substringBefore(
                REGION_SEPARATOR
            ).equals(SPANISH_TAG, ignoreCase = true)
        ) {
            Spanish
        } else {
            English
        }
    }
}
