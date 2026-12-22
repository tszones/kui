package dev.kui.theme

import androidx.compose.ui.graphics.Color
import dev.kui.contrast
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The contrast every built-in palette promises: WCAG 2.2 AA, and AAA text in high contrast.
 * [KuiStateContrastTest] measures what the components draw with these colors.
 */
class KuiPaletteContrastTest {

    private class Palette(val name: String, val colors: KuiColors, val text: Float, val line: Float)

    private val palettes = listOf(
        Palette("light", KuiThemeDefaults.lightColors, text = 4.5f, line = 3f),
        Palette("dark", KuiThemeDefaults.darkColors, text = 4.5f, line = 3f),
        Palette("high contrast light", KuiThemeDefaults.highContrastLightColors, text = 7f, line = 4.5f),
        Palette("high contrast dark", KuiThemeDefaults.highContrastDarkColors, text = 7f, line = 4.5f),
    )

    private val surfaces = listOf<Pair<String, KuiColors.() -> Color>>(
        "background" to { background },
        "card" to { card },
        "muted" to { muted },
    )

    private fun check(name: String, color: Color, against: Color, minimum: Float) {
        val ratio = contrast(color, against)
        println("contrast $name = ${(ratio * 100).roundToInt() / 100f}:1")
        assertTrue(ratio >= minimum, "$name has contrast $ratio, needs $minimum")
    }

    @Test
    fun textReadsOnTheSurfacesItIsMeantFor() = palettes.forEach { palette ->
        with(palette.colors) {
            val pairs = listOf(
                Triple("foreground on background", foreground, background),
                Triple("cardForeground on card", cardForeground, card),
                Triple("foreground on muted", foreground, muted),
                Triple("primaryForeground on primary", primaryForeground, primary),
                Triple("secondaryForeground on secondary", secondaryForeground, secondary),
                Triple("accentForeground on accent", accentForeground, accent),
                Triple("mutedForeground on background", mutedForeground, background),
                Triple("mutedForeground on card", mutedForeground, card),
                Triple("mutedForeground on muted", mutedForeground, muted),
                Triple("destructive on background", destructive, background),
                Triple("destructive on card", destructive, card),
            )
            pairs.forEach { (name, text, surface) -> check("${palette.name}: $name", text, surface, palette.text) }
        }
    }

    @Test
    fun controlOutlinesStandOutFromEverySurface() = palettes.forEach { palette ->
        surfaces.forEach { (name, surface) ->
            check("${palette.name}: input on $name", palette.colors.input, palette.colors.surface(), palette.line)
        }
    }

    @Test
    fun focusRingStandsOutFromEverySurface() = palettes.forEach { palette ->
        surfaces.forEach { (name, surface) ->
            check("${palette.name}: ring on $name", palette.colors.ring, palette.colors.surface(), palette.line)
        }
    }

    /** In case a control draws the ring directly on its fill, without the gap of [kuiFocusRing]. */
    @Test
    fun focusRingStandsOutFromThePrimaryColor() {
        for (palette in palettes.take(2)) {
            check("${palette.name}: ring on primary", palette.colors.ring, palette.colors.primary, 3f)
        }
    }

    /** Cards and dividers are decoration in the normal palettes. High contrast turns them into lines. */
    @Test
    fun highContrastDrawsVisibleBorders() = palettes.drop(2).forEach { palette ->
        surfaces.forEach { (name, surface) ->
            check("${palette.name}: border on $name", palette.colors.border, palette.colors.surface(), 3f)
        }
    }
}
