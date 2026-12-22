package dev.kui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.input.KuiInput
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.switch.KuiSwitch
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiFocusRingTest {

    private val toggles = mapOf<String, @Composable (Modifier) -> Unit>(
        "Button" to { KuiButton({}, it) { Box(Modifier.size(20.dp)) } },
        "IconButton" to { KuiIconButton("Name", {}, it) {} },
        "Checkbox" to { KuiCheckbox(false, {}, it) },
        "RadioButton" to { KuiRadioButton(false, {}, it) },
        "Switch" to { KuiSwitch(false, {}, it) },
        // The row owns the toggle, and the click lands outside the checkbox.
        "Row" to {
            val source = remember { MutableInteractionSource() }
            Row(it.toggleable(false, source, null) {}) {
                KuiCheckbox(false, null, interactionSource = source)
                Box(Modifier.size(width = 80.dp, height = 16.dp))
            }
        },
    )

    private fun check(control: @Composable (Modifier) -> Unit, name: String, byMouse: Boolean, expected: Boolean) = runComposeUiTest {
        val colors = neutralLightColors()
        setContent {
            KuiTheme(colors = colors) {
                Box(Modifier.testTag("surface").background(colors.background).padding(8.dp)) {
                    control(Modifier.testTag("control"))
                }
            }
        }
        val node = onNodeWithTag("control")
        if (byMouse) node.performMouseInput { click() } else node.focusFromKeyboard()
        waitForIdle()
        val rows = onNodeWithTag("surface").drawnColors()
        assertEquals(expected, rows[rows.size / 2][5].isCloseTo(colors.ring), "$name, by mouse: $byMouse")
    }

    @Test
    fun showsAfterTheKeyboardButNotAfterTheMouse() = toggles.forEach { (name, control) ->
        check(control, name, byMouse = false, expected = true)
        check(control, name, byMouse = true, expected = false)
    }

    @Test
    fun textFieldsAlwaysShowIt() {
        val field: @Composable (Modifier) -> Unit = { KuiInput("Text", {}, it.width(80.dp)) }
        check(field, "Input", byMouse = false, expected = true)
        check(field, "Input", byMouse = true, expected = true)
    }
}
