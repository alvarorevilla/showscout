package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.alvarorevilla.showscout.core.designsystem.R

/**
 * Manrope SemiBold (Google Fonts, SIL OFL 1.1: `core/designsystem/fonts/Manrope-OFL.txt`), bundled
 * as a Latin subset. Characters outside it fall back to the system font.
 */
internal val Manrope = FontFamily(Font(R.font.manrope_semibold, FontWeight.SemiBold))

private val Default = Typography()

private fun TextStyle.titleFont() = copy(fontFamily = Manrope, fontWeight = FontWeight.SemiBold)

/**
 * Material's type scale with Manrope for titles (display, headline, title) and Roboto, the system
 * font, for body and label text: personality where it shows, plain legibility where people read.
 */
internal val ScoutTypography = Typography(
    displayLarge = Default.displayLarge.titleFont(),
    displayMedium = Default.displayMedium.titleFont(),
    displaySmall = Default.displaySmall.titleFont(),
    headlineLarge = Default.headlineLarge.titleFont(),
    headlineMedium = Default.headlineMedium.titleFont(),
    headlineSmall = Default.headlineSmall.titleFont(),
    titleLarge = Default.titleLarge.titleFont(),
    titleMedium = Default.titleMedium.titleFont(),
    titleSmall = Default.titleSmall.titleFont()
)
