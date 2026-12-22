package dev.kui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.button.LocalKuiButtonContentColor
import dev.kui.contrast
import dev.kui.drawnColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The contrast of every theme that the registry offers, in all four palettes: 4.5:1 for text and 3:1 for lines, and
 * 7:1 and 4.5:1 in high contrast. `themes.txt` is written by `bun run registry:sync`.
 */
@OptIn(ExperimentalTestApi::class)
class KuiThemesContrastTest {

    private class Palette(val theme: String, val name: String, val colors: KuiColors) {
        val highContrast = name.startsWith("highContrast")
        val text = if (highContrast) 7f else 4.5f
        val line = if (highContrast) 4.5f else 3f
        val surfaces = mapOf("background" to colors.background, "card" to colors.card, "muted" to colors.muted)
    }

    private val palettes = checkNotNull(javaClass.getResource("/themes.txt")).readText().trim().lines().map { line ->
        val (theme, name) = line.split(" ")
        val values = line.split(" ").drop(2).associate { it.substringBefore("=") to Color(0xFF000000 or it.substringAfter("=").toLong(16)) }
        fun color(role: String) = values.getValue(role)
        val colors = KuiColors(
            background = color("background"),
            foreground = color("foreground"),
            card = color("card"),
            cardForeground = color("cardForeground"),
            primary = color("primary"),
            primaryForeground = color("primaryForeground"),
            secondary = color("secondary"),
            secondaryForeground = color("secondaryForeground"),
            muted = color("muted"),
            mutedForeground = color("mutedForeground"),
            accent = color("accent"),
            accentForeground = color("accentForeground"),
            destructive = color("destructive"),
            destructiveForeground = color("destructiveForeground"),
            border = color("border"),
            input = color("input"),
            ring = color("ring"),
        )
        Palette(theme, name, colors)
    }

    private val problems = mutableListOf<String>()

    private fun Palette.check(pair: String, color: Color, against: Color, minimum: Float) {
        val ratio = contrast(color, against)
        if (ratio < minimum) problems += "$theme $name: $pair is $ratio:1, needs $minimum"
    }

    private fun assertNoProblems() = assertTrue(problems.isEmpty(), problems.joinToString("\n"))

    @Test
    fun theFirstThemeIsTheOneInTheSource() {
        assertEquals(
            listOf(
                "light" to KuiThemeDefaults.lightColors,
                "dark" to KuiThemeDefaults.darkColors,
                "highContrastLight" to KuiThemeDefaults.highContrastLightColors,
                "highContrastDark" to KuiThemeDefaults.highContrastDarkColors,
            ),
            palettes.filter { it.theme == "neutral" }.map { it.name to it.colors },
        )
        assertTrue(palettes.size > 4)
    }

    @Test
    fun textReadsOnWhateverComponentsPutItOn() {
        for (palette in palettes) with(palette) {
            for ((surface, behind) in surfaces) {
                check("foreground on $surface", colors.foreground, behind, text)
                check("mutedForeground on $surface", colors.mutedForeground, behind, text)
                check("primary as a link on $surface", colors.primary, behind, text)

                // The fades of KuiButton and KuiIconButton.
                for (fade in listOf(0f, 0.1f, 0.2f)) {
                    val fill = if (fade == 0f) colors.primary else colors.stateFill(colors.primary, colors.primaryForeground, fade)
                    check("primaryForeground, faded by $fade on $surface", colors.primaryForeground, fill.compositeOver(behind), text)
                }
                for (fade in listOf(0f, 0.2f, 0.3f)) {
                    val fill = if (fade == 0f) colors.secondary else colors.stateFill(colors.secondary, colors.secondaryForeground, fade)
                    check("secondaryForeground, faded by $fade on $surface", colors.secondaryForeground, fill.compositeOver(behind), text)
                }
                for (fade in listOf(0f, 0.1f, 0.18f)) {
                    val fill = colors.destructiveFill
                    val state = if (fade == 0f) fill else colors.stateFill(fill, colors.destructiveForeground, fade)
                    check("destructiveForeground, faded by $fade on $surface", colors.destructiveForeground, state.compositeOver(behind), text)
                }
            }
            check("cardForeground on card", colors.cardForeground, colors.card, text)
            check("accentForeground on accent", colors.accentForeground, colors.accent, text)
            // The second line of a selected KuiItem and an icon in the sidebar.
            check("faint accentForeground on accent", colors.accentForeground.copy(alpha = 0.7f).compositeOver(colors.accent), colors.accent, 4.5f)
            for ((surface, behind) in listOf("background" to colors.background, "card" to colors.card)) {
                check("destructive on $surface", colors.destructive, behind, text)
            }
            // A menu item that deletes something, while it is highlighted.
            val tint = colors.destructive.copy(alpha = if (colors.card.luminance() < 0.5f) 0.2f else 0.1f).compositeOver(colors.card)
            check("destructive in a menu", colors.destructive, tint, 4.5f)
        }
        assertNoProblems()
    }

    @Test
    fun linesStandOutFromEverySurface() {
        for (palette in palettes) with(palette) {
            for ((surface, behind) in surfaces) {
                check("input on $surface", colors.input, behind, line)
                check("ring on $surface", colors.ring, behind, line)
                // A checkbox or a switch that is on.
                check("primary on $surface", colors.primary, behind, line)
                if (highContrast) check("border on $surface", colors.border, behind, 3f)
            }
            // Rows, tabs, and menu items draw the ring on their own background.
            check("ring on accent", colors.ring, colors.accent, line)
        }
        assertNoProblems()
    }

    /** What is drawn, and not what this test thinks is drawn: every kind of button on a card, in every state. */
    @Test
    fun drawnButtonsReadInEveryState() = runComposeUiTest {
        var shown by mutableStateOf(palettes.first())
        val labels = mutableMapOf<KuiButtonVariant, Color>()
        setContent {
            key(shown) {
                KuiTheme(colors = shown.colors, motion = KuiMotion(0, 0)) {
                    Column(Modifier.background(shown.colors.card)) {
                        for (variant in KuiButtonVariant.entries) {
                            Box(Modifier.testTag("$variant").padding(8.dp)) {
                                KuiButton({}, variant = variant) {
                                    labels[variant] = LocalKuiButtonContentColor.current
                                    Box(Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        for (palette in palettes) with(palette) {
            shown = this
            waitForIdle()
            for (variant in KuiButtonVariant.entries) {
                val button = onNodeWithTag("$variant")
                // 3dp into the button, left of its label.
                fun measure(state: String) = check("$variant $state", labels.getValue(variant), button.drawnColors().let { it[it.size / 2][8 + 3] }, text)
                measure("default")
                button.performMouseInput { moveTo(center) }
                measure("hovered")
                button.performMouseInput { press() }
                measure("pressed")
                button.performMouseInput { release(); exit() }
            }
        }
        assertNoProblems()
    }
}
