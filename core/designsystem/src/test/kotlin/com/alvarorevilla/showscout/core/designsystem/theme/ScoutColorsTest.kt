package com.alvarorevilla.showscout.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

/** Spec A1 and A3: the brand palette is complete, neutral and readable in both themes. */
class ScoutColorsTest {

    private val schemes = listOf(
        LIGHT to (ScoutLightColorScheme to lightColorScheme()),
        DARK to (ScoutDarkColorScheme to darkColorScheme())
    )

    @Test
    fun `GIVEN both schemes WHEN compared with Material's baseline THEN no tinted default remains`() {
        schemes.forEach { (theme, pair) ->
            val (brand, baseline) = pair
            val leftovers = BRANDED_ROLES.indices.filter { i ->
                val role = BRANDED_ROLES[i]
                role(brand) == role(baseline) && !role(brand).isGrey()
            }
            assertEquals(emptyList(), leftovers, theme)
        }
    }

    @Test
    fun `GIVEN both schemes WHEN reading the brand roles THEN amber accent and graphite or off-white`() {
        assertEquals(AMBER, ScoutDarkColorScheme.primary)
        assertEquals(AMBER, ScoutDarkColorScheme.primaryContainer)
        assertEquals(AMBER, ScoutLightColorScheme.primaryContainer)
        assertEquals(GRAPHITE, ScoutDarkColorScheme.background)
        assertEquals(OFF_WHITE, ScoutLightColorScheme.background)
    }

    @Test
    fun `GIVEN both schemes WHEN reading the neutral roles THEN pure greys, no tint`() {
        schemes.forEach { (theme, pair) ->
            val tinted = NEUTRAL_ROLES.indices.filter { i ->
                !NEUTRAL_ROLES[i](pair.first).isGrey()
            }
            assertEquals(emptyList(), tinted, theme)
        }
    }

    @Test
    fun `GIVEN both schemes WHEN measuring contrast THEN text 4,5 to 1 and UI parts 3 to 1`() {
        schemes.forEach { (theme, pair) ->
            val scheme = pair.first
            TEXT_PAIRS.forEachIndexed { index, colors ->
                val (foreground, background) = colors(scheme)
                assertTrue(contrast(foreground, background) >= TEXT_CONTRAST, theme + PAIR + index)
            }
            assertTrue(contrast(scheme.outline, scheme.surface) >= UI_CONTRAST, theme + OUTLINE)
        }
    }

    /**
     * Channels at most 2/255 apart: the off-white #FAFAF8 counts as neutral, Material's lilac
     * tints (#FEFBFF, #E7E0EC) do not.
     */
    private fun Color.isGrey() =
        maxOf(red, green, blue) - minOf(red, green, blue) <= MAX_CHANNEL_SPREAD

    /** WCAG contrast ratio. */
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + LUMINANCE_OFFSET
        val lb = b.luminance() + LUMINANCE_OFFSET
        return (max(la, lb) / min(la, lb)).toDouble()
    }

    private companion object {
        const val LIGHT = "light"
        const val DARK = "dark"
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
         * Every role except error and scrim, which keep Material's values on purpose. A role equal
         * to the baseline only fails if tinted: enough because Material's neutrals are all lilac.
         */
        val BRANDED_ROLES: List<(ColorScheme) -> Color> = NEUTRAL_ROLES + listOf(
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
         * Foreground on background, in order: body, secondary text, links and star, button, text on
         * primary, snackbar text and action, placeholder icon, scrolled top bar (failures report the index).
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
