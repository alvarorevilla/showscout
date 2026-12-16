package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.alvarorevilla.showscout.core.designsystem.R

/** A Latin subset (SIL OFL 1.1, `fonts/Manrope-OFL.txt`); other characters use the system font. */
internal val Manrope = FontFamily(Font(R.font.manrope_semibold, FontWeight.SemiBold))

private val Default = Typography()

private fun TextStyle.titleFont() = copy(fontFamily = Manrope, fontWeight = FontWeight.SemiBold)

/** Manrope for titles, Roboto for body and labels. See decision "Typography". */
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
