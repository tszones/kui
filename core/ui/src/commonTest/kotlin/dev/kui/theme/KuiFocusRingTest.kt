package dev.kui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.textarea.KuiTextarea
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.isFocused
import dev.kui.readUntil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
                KuiCheckbox(false, null, Modifier.testTag("ring"), interactionSource = source)
                Box(Modifier.size(width = 80.dp, height = 16.dp))
            }
        },
    )

    private fun check(control: @Composable (Modifier) -> Unit, name: String, byMouse: Boolean, expected: Boolean) = runComposeUiTest {
        val colors = KuiThemeDefaults.lightColors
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
        val shows = readUntil({ it == expected }) {
            val rows = onNodeWithTag("surface").drawnColors()
            rows[rows.size / 2][5].isCloseTo(colors.ring)
        }
        assertEquals(expected, shows, "$name, by mouse: $byMouse, focused: ${node.isFocused()}")
    }

    @Test
    fun showsAfterTheKeyboardButNotAfterTheMouse() = toggles.forEach { (name, control) ->
        check(control, name, byMouse = false, expected = true)
        check(control, name, byMouse = true, expected = false)
    }

    /** Android does this when the control that has focus goes away: it moves focus to the first control of the new page. */
    @Test
    fun showsOnAControlThatGetsFocusWhileItIsAdded() = runComposeUiTest {
        val colors = KuiThemeDefaults.lightColors
        val requester = FocusRequester()
        var added by mutableStateOf(false)
        setContent {
            KuiTheme(colors = colors) {
                Row {
                    KuiButton({}, Modifier.testTag("first")) {}
                    if (added) {
                        Box(Modifier.testTag("surface").background(colors.background).padding(8.dp)) {
                            KuiButton({}, Modifier.testTag("control").focusRequester(requester)) { Box(Modifier.size(20.dp)) }
                        }
                        Box(RequestFocusOnAttach(requester))
                    }
                }
            }
        }
        onNodeWithTag("first").focusFromKeyboard()
        added = true
        waitForIdle()
        onNodeWithTag("control").assertIsFocused()
        val rows = onNodeWithTag("surface").drawnColors()
        assertTrue(rows[rows.size / 2][5].isCloseTo(colors.ring))
    }

    private data class RequestFocusOnAttach(val requester: FocusRequester) : ModifierNodeElement<RequestFocusOnAttach.Node>() {
        override fun create() = Node(requester)
        override fun update(node: Node) = Unit

        class Node(val requester: FocusRequester) : Modifier.Node() {
            override fun onAttach() {
                requester.requestFocus()
            }
        }
    }

    @Test
    fun textFieldsAlwaysShowIt() {
        val field: @Composable (Modifier) -> Unit = { KuiInput("Text", {}, it.width(80.dp)) }
        check(field, "Input", byMouse = false, expected = true)
        check(field, "Input", byMouse = true, expected = true)
    }

    /** Tab scrolls a control just into view, at the edge of the window. */
    @Test
    fun scrollingToAControlShowsTheWholeRing() {
        val controls = toggles + mapOf<String, @Composable (Modifier) -> Unit>(
            "Input" to { KuiInput("Text", {}, it.width(80.dp)) },
            "PasswordInput" to { KuiPasswordInput("Text", {}, it.width(80.dp)) },
            "Textarea" to { KuiTextarea("Text", {}, it.width(80.dp)) },
        )
        controls.forEach { (name, control) ->
            // Scrolls down to a control below the viewport, and up to one above it.
            for (start in listOf(0, 10_000)) runComposeUiTest {
                setContent {
                    KuiTheme(appearance = KuiAppearance.Light) {
                        Column(Modifier.size(200.dp).testTag("viewport").verticalScroll(rememberScrollState(start))) {
                            Spacer(Modifier.height(600.dp))
                            control(Modifier.testTag("control"))
                            Spacer(Modifier.height(600.dp))
                        }
                    }
                }
                onNodeWithTag("control").focusFromKeyboard()
                waitForIdle()
                val tag = if (name == "Row") "ring" else "control"
                // Scrolling rounds to whole pixels.
                val ring = with(density) { 4.dp.toPx() } - 1
                val (above, below) = readUntil({ (above, below) -> above >= ring && below >= ring }) {
                    val viewport = onNodeWithTag("viewport").fetchSemanticsNode().boundsInRoot
                    val node = onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
                    val top = node.positionInRoot.y
                    top - viewport.top to viewport.bottom - top - node.size.height
                }
                val focused = onNodeWithTag("control").isFocused()
                assertTrue(above >= ring && below >= ring, "$name from $start: $above above, $below below, focused: $focused")
            }
        }
    }
}
