package dev.kui.components.buttongroup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.TestBack
import dev.kui.components.dropdownmenu.KuiDropdownMenu
import dev.kui.components.dropdownmenu.KuiDropdownMenuContent
import dev.kui.components.menu.KuiMenuItem
import dev.kui.components.overlay.kuiOpens
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class KuiSplitButtonTest {
    @Test
    fun onlyTheTriggerOpensTheMenuAndGetsFocusBack() = runComposeUiTest {
        val back = TestBack()
        var open by mutableStateOf(false)
        val actions = mutableListOf<String>()
        setContent {
            back.Provide {
                KuiTheme(motion = KuiMotion(0, 0)) {
                    KuiButtonGroup {
                        KuiButtonGroupItem("Send", { actions += "now" })
                        KuiDropdownMenu(open, { open = it }) {
                            KuiButtonGroupItem("More", { open = true }, Modifier.kuiOpens(open) { open = it })
                            KuiDropdownMenuContent {
                                KuiMenuItem("Tomorrow", { actions += "later" })
                            }
                        }
                    }
                }
            }
        }
        onNodeWithText("Send").performTouchInput { click() }
        waitForIdle()
        assertFalse(open)
        val trigger = onNodeWithText("More")
        trigger.focusFromKeyboard()
        trigger.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("Tomorrow").assertIsFocused()
        onNode(isPopup()).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertFalse(open)
        trigger.assertIsFocused()
        assertEquals(listOf("now", "later"), actions)
    }
}
