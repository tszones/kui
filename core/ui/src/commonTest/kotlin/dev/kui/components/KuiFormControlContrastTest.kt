package dev.kui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.textarea.KuiTextarea
import dev.kui.contrast
import dev.kui.drawnColors
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralHighContrastDarkColors
import dev.kui.theme.neutralHighContrastLightColors
import dev.kui.theme.neutralLightColors
import dev.kui.toMeasure
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/** Measures the rendered pixels, so it also covers the disabled opacity. */
@OptIn(ExperimentalTestApi::class)
class KuiFormControlContrastTest {

    /** Shows one control after the other in one window. A window for each would take minutes on a device. */
    private class Window(private val test: ComposeUiTest) {
        private var shown by mutableStateOf<@Composable () -> Unit>({})

        init {
            test.setContent {
                CompositionLocalProvider(LocalDensity provides Density(4f)) {
                    key(shown) { shown() }
                }
            }
        }

        /**
         * One color per dp on the horizontal line through the middle of the control, drawn at 4x
         * density so that antialiasing does not dilute the 1dp borders.
         */
        fun middleLine(
            appearance: KuiAppearance,
            surface: Color,
            highContrast: Boolean = false,
            control: @Composable () -> Unit,
        ): List<Color> {
            shown = {
                KuiTheme(appearance = appearance, highContrast = highContrast) {
                    Box(Modifier.testTag("surface").background(surface).padding(8.dp)) {
                        control()
                    }
                }
            }
            test.waitForIdle()
            val rows = test.onNodeWithTag("surface").drawnColors()
            return rows[rows.size / 2]
        }
    }

    private class Surface(val appearance: KuiAppearance, val name: String, val color: Color)

    private fun forEachSurface(check: Window.(KuiAppearance, String, Color) -> Unit) {
        val surfaces = mapOf(KuiAppearance.Light to neutralLightColors(), KuiAppearance.Dark to neutralDarkColors())
            .flatMap { (appearance, colors) ->
                listOf(
                    Surface(appearance, "background", colors.background),
                    Surface(appearance, "card", colors.card),
                    Surface(appearance, "muted", colors.muted),
                )
            }
        runComposeUiTest {
            val window = Window(this)
            surfaces.toMeasure().forEach { window.check(it.appearance, it.name, it.color) }
        }
    }

    private fun report(name: String, ratio: Float) {
        println("contrast $name = ${(ratio * 100).roundToInt() / 100f}:1")
        assertTrue(ratio >= 3f, "$name has contrast $ratio")
    }

    @Test
    fun controlBordersStandOutFromTheSurface() = forEachSurface { appearance, name, surface ->
        for (enabled in listOf(true, false)) for (on in listOf(false, true)) {
            val controls = mapOf<String, @Composable () -> Unit>(
                "checkbox" to { KuiCheckbox(on, {}, enabled = enabled) },
                "radio" to { KuiRadioButton(on, {}, enabled = enabled) },
                "switch" to { KuiSwitch(on, {}, enabled = enabled) },
            )
            controls.forEach { (control, content) ->
                val edge = middleLine(appearance, surface, control = content)[8]
                val state = "$control on=$on enabled=$enabled $appearance/$name"
                val ratio = contrast(edge, surface)
                // WCAG exempts disabled controls; they still have to be visible.
                if (control == "switch" && !on && !enabled) {
                    println("contrast $state = ${(ratio * 100).roundToInt() / 100f}:1")
                    assertTrue(ratio >= 1.8f, "$state has contrast $ratio")
                } else {
                    report(state, ratio)
                }
            }
        }
    }

    @Test
    fun textFieldBordersStandOutFromTheSurface() = forEachSurface { appearance, name, surface ->
        for (isError in listOf(false, true)) {
            val fields = mapOf<String, @Composable () -> Unit>(
                "input" to { KuiInput("", {}, Modifier.width(80.dp), isError = isError) },
                "password input" to { KuiPasswordInput("", {}, Modifier.width(80.dp), isError = isError) },
                "textarea" to { KuiTextarea("", {}, Modifier.width(80.dp), isError = isError) },
            )
            fields.forEach { (field, content) ->
                val line = middleLine(appearance, surface, control = content)
                val edge = line[8]
                report("$field error=$isError $appearance/$name", contrast(edge, surface))
                // The field is filled with the background color, so the border has two sides.
                report("$field error=$isError inside $appearance/$name", contrast(edge, line[11]))
            }
        }
    }

    /**
     * The label or icon identifies an outline button, so its border is as faint as that of a card
     * in the normal themes. In the high contrast themes it has to be a visible line.
     */
    @Test
    fun outlineButtonBordersStandOutInHighContrast() = runComposeUiTest {
        val window = Window(this)
        val palettes = mapOf(
            KuiAppearance.Light to neutralHighContrastLightColors(),
            KuiAppearance.Dark to neutralHighContrastDarkColors(),
        )
        for ((appearance, colors) in palettes.entries.toMeasure()) {
            val surfaces = mapOf("background" to colors.background, "card" to colors.card, "muted" to colors.muted)
            for ((name, surface) in surfaces.entries.toMeasure()) {
                val button = window.middleLine(appearance, surface, highContrast = true) {
                    KuiButton({}, variant = KuiButtonVariant.Outline) { Box(Modifier.width(20.dp)) }
                }
                report("high contrast outline button $appearance/$name", contrast(button[8], surface))
                val iconButton = window.middleLine(appearance, surface, highContrast = true) {
                    KuiIconButton("Name", {}, variant = KuiIconButtonVariant.Outline) {}
                }
                report("high contrast outline icon button $appearance/$name", contrast(iconButton[8], surface))
            }
        }
    }

    @Test
    fun switchThumbStandsOutFromTheTrack() = forEachSurface { appearance, name, surface ->
        for (on in listOf(false, true)) {
            val line = middleLine(appearance, surface) { KuiSwitch(on, {}) }
            // 8dp padding + thumb center (10dp or 26dp) and the empty part of the track.
            val thumb = line[8 + if (on) 26 else 10]
            val track = line[8 + if (on) 10 else 26]
            report("switch thumb on=$on $appearance/$name", contrast(thumb, track))
        }
    }
}
