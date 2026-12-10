package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Brand palette "Cine": an amber accent (cinema, ratings) on graphite and off-white, with pure
 * neutral greys, so nothing looks like Material's default indigo or lilac. Every role is set:
 * a role left out would fall back to Material's baseline purple. Error roles keep Material's red.
 * Contrast (text ≥ 4.5:1, borders ≥ 3:1) is checked by ScoutColorsTest.
 */

internal val Amber = Color(0xFFF5A524)

/** Amber dark enough for text and the star on off-white (the bright amber is ~2:1 there). */
internal val AmberDark = Color(0xFF8A5A00)
private val OnAmber = Color(0xFF221600)
internal val Graphite = Color(0xFF121212)
internal val OffWhite = Color(0xFFFAFAF8)

/**
 * Light: off-white surfaces, near-black text, dark amber for text accents (links, star, cursor);
 * filled buttons use the bright amber container with dark text.
 */
internal val ScoutLightColorScheme = lightColorScheme(
    primary = AmberDark,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Amber,
    onPrimaryContainer = OnAmber,
    inversePrimary = Amber,
    secondary = Color(0xFF5C5C5C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E5E5),
    onSecondaryContainer = Color(0xFF1C1C1C),
    tertiary = Color(0xFF7A5C2E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE2B8),
    onTertiaryContainer = Color(0xFF2A1800),
    background = OffWhite,
    onBackground = Color(0xFF1A1A1A),
    surface = OffWhite,
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFE8E8E8),
    onSurfaceVariant = Color(0xFF595959),
    surfaceTint = AmberDark,
    inverseSurface = Color(0xFF2E2E2E),
    inverseOnSurface = Color(0xFFF2F2F2),
    outline = Color(0xFF858585),
    outlineVariant = Color(0xFFD6D6D6),
    surfaceBright = OffWhite,
    surfaceDim = Color(0xFFDADADA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F4F2),
    surfaceContainer = Color(0xFFEEEEEC),
    surfaceContainerHigh = Color(0xFFE8E8E6),
    surfaceContainerHighest = Color(0xFFE2E2E0)
)

/** Dark: graphite surfaces, light grey text, the bright amber for accents and buttons. */
internal val ScoutDarkColorScheme = darkColorScheme(
    primary = Amber,
    onPrimary = OnAmber,
    primaryContainer = Amber,
    onPrimaryContainer = OnAmber,
    inversePrimary = AmberDark,
    secondary = Color(0xFFC4C4C4),
    onSecondary = Color(0xFF2E2E2E),
    secondaryContainer = Color(0xFF3A3A3A),
    onSecondaryContainer = Color(0xFFE6E6E6),
    tertiary = Color(0xFFE8C38A),
    onTertiary = Color(0xFF3A2A00),
    tertiaryContainer = Color(0xFF5A4310),
    onTertiaryContainer = Color(0xFFFFE2B8),
    background = Graphite,
    onBackground = Color(0xFFEDEDED),
    surface = Graphite,
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB3B3B3),
    surfaceTint = Amber,
    inverseSurface = Color(0xFFE6E6E6),
    inverseOnSurface = Color(0xFF1F1F1F),
    outline = Color(0xFF7C7C7C),
    outlineVariant = Color(0xFF3A3A3A),
    surfaceBright = Color(0xFF383838),
    surfaceDim = Graphite,
    surfaceContainerLowest = Color(0xFF0D0D0D),
    surfaceContainerLow = Color(0xFF1A1A1A),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF282828),
    surfaceContainerHighest = Color(0xFF333333)
)
