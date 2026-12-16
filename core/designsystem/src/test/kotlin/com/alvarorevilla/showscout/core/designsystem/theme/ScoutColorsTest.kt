package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.assertEquals
import org.junit.Test

/** The brand palette is complete, neutral and readable in both themes. */
class ScoutColorsTest {

    private val schemes = listOf(
        LIGHT_SCHEME_NAME to (ScoutLightColorScheme to lightColorScheme()),
        DARK_SCHEME_NAME to (ScoutDarkColorScheme to darkColorScheme())
    )

    @Test
    fun `GIVEN both schemes WHEN compared with Material's baseline THEN no tinted default`() {
        // When
        val leftovers = schemes.associate { (theme, pair) ->
            val (brand, baseline) = pair
            theme to ACCENT_ROLES.indices.filter { i ->
                val role = ACCENT_ROLES[i]
                role(brand) == role(baseline) && !role(brand).isGray()
            }
        }

        // Then
        assertEquals(NONE_PER_SCHEME, leftovers)
    }

    @Test
    fun `GIVEN both schemes WHEN reading brand roles THEN amber accent, graphite or off-white`() {
        // When
        val roles = listOf(
            ScoutDarkColorScheme.primary,
            ScoutDarkColorScheme.primaryContainer,
            ScoutLightColorScheme.primaryContainer,
            ScoutDarkColorScheme.background,
            ScoutLightColorScheme.background
        )

        // Then
        assertEquals(listOf(AMBER, AMBER, AMBER, GRAPHITE, OFF_WHITE), roles)
    }

    @Test
    fun `GIVEN both schemes WHEN reading the neutral roles THEN pure grays, no tint`() {
        // When
        val tinted = schemes.associate { (theme, pair) ->
            theme to NEUTRAL_ROLES.indices.filter { i -> !NEUTRAL_ROLES[i](pair.first).isGray() }
        }

        // Then
        assertEquals(NONE_PER_SCHEME, tinted)
    }

    @Test
    fun `GIVEN both schemes WHEN measuring contrast THEN text 4½ to 1 and UI parts 3 to 1`() {
        // When: the pairs below the minimum, per theme
        val failures = schemes.flatMap { (theme, pair) ->
            val scheme = pair.first
            val text = TEXT_PAIRS.indices.filter { index ->
                val (foreground, background) = TEXT_PAIRS[index](scheme)
                contrast(foreground, background) < TEXT_CONTRAST
            }.map { index -> theme + PAIR + index }
            val outline = (theme + OUTLINE)
                .takeIf { contrast(scheme.outline, scheme.surface) < UI_CONTRAST }
            text + listOfNotNull(outline)
        }

        // Then
        assertEquals(emptyList(), failures)
    }

    /** Channels at most 2.5/255 apart: off-white #FAFAF8 passes, Material's lilac tints do not. */
    private fun Color.isGray() =
        maxOf(red, green, blue) - minOf(red, green, blue) <= MAX_CHANNEL_SPREAD

    /** WCAG contrast ratio. */
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + LUMINANCE_OFFSET
        val lb = b.luminance() + LUMINANCE_OFFSET
        return (max(la, lb) / min(la, lb)).toDouble()
    }

    private companion object {
        const val LIGHT_SCHEME_NAME = "light"
        const val DARK_SCHEME_NAME = "dark"

        /** No offending role in either scheme. */
        val NONE_PER_SCHEME: Map<String, List<Int>> =
            mapOf(LIGHT_SCHEME_NAME to emptyList(), DARK_SCHEME_NAME to emptyList())

        const val PAIR = " text pair #"
        const val OUTLINE = " outline"
        const val TEXT_CONTRAST = 4.5
        const val UI_CONTRAST = 3.0
        const val LUMINANCE_OFFSET = 0.05f
        const val MAX_CHANNEL_SPREAD = 2.5f / 255
        val AMBER = Color(0xFFF5A524)
        val GRAPHITE = Color(0xFF121212)
        val OFF_WHITE = Color(0xFFFAFAF8)

        /** Neutral roles: surfaces, text and lines (failures report the index in this list). */
        val NEUTRAL_ROLES: List<(ColorScheme) -> Color> = listOf(
            { it.background },
            { it.onBackground },
            { it.surface },
            { it.onSurface },
            { it.surfaceVariant },
            { it.onSurfaceVariant },
            { it.inverseSurface },
            { it.inverseOnSurface },
            { it.outline },
            { it.outlineVariant },
            { it.surfaceBright },
            { it.surfaceDim },
            { it.surfaceContainer },
            { it.surfaceContainerHigh },
            { it.surfaceContainerHighest },
            { it.surfaceContainerLow },
            { it.surfaceContainerLowest }
        )

        /**
         * Accent roles; error and scrim keep Material's values. A role equal to the baseline
         * fails only if tinted, which is enough because Material's neutrals are all lilac.
         */
        val ACCENT_ROLES: List<(ColorScheme) -> Color> = listOf(
            { it.primary },
            { it.onPrimary },
            { it.primaryContainer },
            { it.onPrimaryContainer },
            { it.inversePrimary },
            { it.secondary },
            { it.onSecondary },
            { it.secondaryContainer },
            { it.onSecondaryContainer },
            { it.tertiary },
            { it.onTertiary },
            { it.tertiaryContainer },
            { it.onTertiaryContainer },
            { it.surfaceTint }
        )

        /**
         * Foreground on background, in order: body, secondary, links and star, button, on primary,
         * snackbar, placeholder icon, on a container (failures report the index).
         */
        val TEXT_PAIRS: List<(ColorScheme) -> Pair<Color, Color>> = listOf(
            { it.onSurface to it.surface },
            { it.onSurfaceVariant to it.surface },
            { it.primary to it.surface },
            { it.onPrimaryContainer to it.primaryContainer },
            { it.onPrimary to it.primary },
            { it.inverseOnSurface to it.inverseSurface },
            { it.inversePrimary to it.inverseSurface },
            { it.onSurfaceVariant to it.surfaceVariant },
            { it.onSurface to it.surfaceContainer }
        )
    }
}
