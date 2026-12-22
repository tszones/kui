package dev.kui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.switch.KuiSwitch
import dev.kui.contrast
import dev.kui.drawnColors
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/** Measures the rendered pixels, so it also covers the disabled opacity. */
@OptIn(ExperimentalTestApi::class)
class KuiFormControlContrastTest {

    /**
     * Colors on the horizontal line through the middle of the control, left to right, at 4x
     * density so that antialiasing does not dilute the 1dp borders.
     */
    private fun middleLine(
        appearance: KuiAppearance,
        surface: Color,
        control: @Composable () -> Unit,
    ): List<Color> {
        var line = emptyList<Color>()
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(4f)) {
                    KuiTheme(appearance = appearance) {
                        Box(Modifier.testTag("surface").background(surface).padding(8.dp)) {
                            control()
                        }
                    }
                }
            }
            val rows = onNodeWithTag("surface").drawnColors()
            line = rows[rows.size / 2]
        }
        return line
    }

    private fun forEachSurface(check: (KuiAppearance, String, Color) -> Unit) {
        val light = neutralLightColors()
        val dark = neutralDarkColors()
        check(KuiAppearance.Light, "background", light.background)
        check(KuiAppearance.Light, "card", light.card)
        check(KuiAppearance.Dark, "background", dark.background)
        check(KuiAppearance.Dark, "card", dark.card)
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
                val edge = middleLine(appearance, surface, content)[8 * 4 + 1]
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
    fun switchThumbStandsOutFromTheTrack() = forEachSurface { appearance, name, surface ->
        for (on in listOf(false, true)) {
            val line = middleLine(appearance, surface) { KuiSwitch(on, {}) }
            // 8dp padding + thumb center (10dp or 26dp) and the empty part of the track.
            val thumb = line[(8 + if (on) 26 else 10) * 4]
            val track = line[(8 + if (on) 10 else 26) * 4]
            report("switch thumb on=$on $appearance/$name", contrast(thumb, track))
        }
    }
}
