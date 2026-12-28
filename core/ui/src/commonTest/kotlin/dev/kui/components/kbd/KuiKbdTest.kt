package dev.kui.components.kbd

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiKbdTest {
    @Test
    fun oneAnnouncementAndNoTabStop() = runComposeUiTest {
        setContent {
            TestWindow {
                KuiTheme {
                    Column {
                        BasicText("Before", Modifier.testTag("before").focusable())
                        KuiKbd("Esc", contentDescription = "Escape")
                        KuiKbd("Ctrl", "P")
                        KuiKbd("F1", contentDescription = null)
                        BasicText("After", Modifier.testTag("after").focusable())
                    }
                }
            }
        }
        onNodeWithContentDescription("Escape").assertHasNoClickAction()
        onNodeWithContentDescription("Ctrl + P").assertHasNoClickAction()
        onNodeWithText("Esc").assertDoesNotExist()
        onNodeWithContentDescription("F1").assertDoesNotExist()
        onNodeWithTag("before").focusFromKeyboard()
        onNodeWithTag("before").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("after").assertIsFocused()
    }

    @Test
    fun chordCanWrapBetweenKeys() = runComposeUiTest {
        setContent {
            TestWindow(2f, LayoutDirection.Rtl) {
                KuiTheme { KuiKbd("Control", "Shift", "P", modifier = Modifier.width(140.dp)) }
            }
        }
        fun bounds(text: String) = onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(bounds("Control").bottom < bounds("Shift").top)
        assertTrue(bounds("Shift").left > bounds("P").left)
    }
}
