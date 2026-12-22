package dev.kui.components.contextmenu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.input.KuiInput
import dev.kui.components.menu.KuiMenuItem
import dev.kui.focusFromKeyboard
import dev.kui.popupsAreInTheSameWindow
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.kuiKeepsLongPress
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiContextMenuTest {

    private var chosen = emptyList<String>()
    private var clicks = 0

    private fun ComposeUiTest.setPage(enabled: Boolean = true) = setContent {
        KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
            Box(Modifier.fillMaxSize()) {
                KuiContextMenu(
                    items = {
                        KuiMenuItem("Rename", { chosen += "Rename" })
                        KuiMenuItem("Delete", { chosen += "Delete" })
                    },
                    modifier = Modifier.padding(20.dp).testTag("area"),
                    enabled = enabled,
                ) {
                    Box(Modifier.size(300.dp, 200.dp)) {
                        KuiButton({ clicks++ }, Modifier.testTag("button")) { KuiButtonText("File") }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.assertClosed() = onNode(isPopup()).assertDoesNotExist()

    private fun ComposeUiTest.at(x: Int, y: Int): Offset = with(density) { Offset(x.dp.toPx(), y.dp.toPx()) }

    @Test
    fun opensWhereTheRightButtonIsPressed() = runComposeUiTest {
        setPage()
        onNodeWithTag("area").performMouseInput { rightClick(at(100, 80)) }
        waitForIdle()
        onNodeWithText("Rename").assertIsDisplayed()
        assertEquals(0, clicks)
        if (popupsAreInTheSameWindow) {
            val row = onNodeWithText("Rename").getBoundsInRoot()
            // The mouse is at 120, 100: 2dp of gap, 1dp of border, 4dp of padding.
            assertTrue(abs((row.left - 127.dp).value) <= 2f, "left is ${row.left}")
            assertTrue(abs((row.top - 105.dp).value) <= 2f, "top is ${row.top}")
        }
        // The row and not a point in the popup: Android can move the window of the popup after Compose is idle.
        onNodeWithText("Rename").performMouseInput { click() }
        waitForIdle()
        assertEquals(listOf("Rename"), chosen)
        assertClosed()
    }

    @Test
    fun theRightButtonMovesItAndTheLeftButtonClosesIt() = runComposeUiTest {
        if (!popupsAreInTheSameWindow) return@runComposeUiTest
        setPage()
        onNodeWithTag("area").performMouseInput { rightClick(at(200, 150)) }
        waitForIdle()
        val before = onNodeWithText("Rename").getBoundsInRoot()
        onNode(isPopup()).performMouseInput { rightClick(at(60, 60)) }
        waitForIdle()
        val after = onNodeWithText("Rename").getBoundsInRoot()
        assertTrue(abs((before.left - after.left - 160.dp).value) <= 2f, "moved from $before to $after")
        onNode(isPopup()).performMouseInput { click(at(30, 30)) }
        waitForIdle()
        assertClosed()
    }

    @Test
    fun aHeldFingerOpensItAndDoesNotClick() = runComposeUiTest {
        setPage()
        onNodeWithTag("button").performTouchInput { longClick() }
        waitForIdle()
        onNodeWithText("Delete").assertIsDisplayed()
        assertEquals(0, clicks)
        onNodeWithText("Delete").performTouchInput { click() }
        waitForIdle()
        assertEquals(listOf("Delete"), chosen)
        assertClosed()
    }

    @Test
    fun aTapAndALeftClickAreUpToTheContent() = runComposeUiTest {
        setPage()
        onNodeWithTag("button").performTouchInput { click() }
        onNodeWithTag("button").performMouseInput { click() }
        waitForIdle()
        assertEquals(2, clicks)
        assertClosed()
    }

    @Test
    fun theKeyboardOpensItAtTheFirstItemAndReturns() = runComposeUiTest {
        setPage()
        onNodeWithTag("button").focusFromKeyboard()
        onNodeWithTag("button").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.F10) } }
        waitForIdle()
        onNodeWithText("Rename").assertIsFocused()
        onNode(isPopup()).performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        onNode(isPopup()).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(listOf("Delete"), chosen)
        assertClosed()
        onNodeWithTag("button").assertIsFocused()
    }

    @Test
    fun theMenuKeyOpensIt() = runComposeUiTest {
        setPage()
        onNodeWithTag("button").focusFromKeyboard()
        onNodeWithTag("button").performKeyInput { pressKey(Key.Menu) }
        waitForIdle()
        onNodeWithText("Rename").assertIsFocused()
    }

    @Test
    fun screenReadersOpenItWithALongClick() = runComposeUiTest {
        setPage()
        onNodeWithTag("area").performSemanticsAction(SemanticsActions.OnLongClick)
        waitForIdle()
        onNodeWithText("Rename").assertIsDisplayed()
    }

    @Test
    fun aDisabledMenuDoesNotOpen() = runComposeUiTest {
        setPage(enabled = false)
        onNodeWithTag("area").performMouseInput { rightClick(at(100, 80)) }
        onNodeWithTag("button").performTouchInput { longClick() }
        waitForIdle()
        assertClosed()
    }

    // What is inside may want the same press.

    private fun ComposeUiTest.setField(field: @Composable () -> Unit) = setContent {
        KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
            KuiContextMenu(items = { KuiMenuItem("Rename", {}) }) {
                Box(Modifier.size(300.dp, 200.dp)) { field() }
            }
        }
    }

    @Test
    fun aTextFieldKeepsAHeldFinger() = runComposeUiTest {
        setField { KuiInput("words", {}, Modifier.testTag("field")) }
        onNodeWithTag("field").performTouchInput { longClick(center) }
        waitForIdle()
        onNodeWithText("Rename").assertDoesNotExist()
    }

    @Test
    fun aTextFieldKeepsTheRightButton() = runComposeUiTest {
        setField { KuiInput("words", {}, Modifier.testTag("field")) }
        onNodeWithTag("field").performMouseInput { rightClick(center) }
        waitForIdle()
        onNodeWithText("Rename").assertDoesNotExist()
    }

    @Test
    fun whatKeepsOnlyALongPressLeavesTheRightButton() = runComposeUiTest {
        setField { Box(Modifier.size(100.dp).kuiKeepsLongPress().testTag("field")) }
        onNodeWithTag("field").performTouchInput { longClick(center) }
        waitForIdle()
        onNodeWithText("Rename").assertDoesNotExist()
        onNodeWithTag("field").performMouseInput { rightClick(center) }
        waitForIdle()
        onNodeWithText("Rename").assertIsDisplayed()
    }

    @Test
    fun theInnerOneOfTwoMenusOpens() {
        for (press in listOf<ComposeUiTest.() -> Unit>(
            { onNodeWithTag("inner").performMouseInput { rightClick(center) } },
            { onNodeWithTag("inner").performTouchInput { longClick(center) } },
        )) runComposeUiTest {
            setContent {
                KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                    KuiContextMenu(items = { KuiMenuItem("New folder", {}) }) {
                        Box(Modifier.size(300.dp, 200.dp)) {
                            KuiContextMenu(items = { KuiMenuItem("Rename", {}) }) {
                                Box(Modifier.size(100.dp).testTag("inner"))
                            }
                        }
                    }
                }
            }
            press()
            waitForIdle()
            onNodeWithText("Rename").assertIsDisplayed()
            onNodeWithText("New folder").assertDoesNotExist()
        }
    }

    @Test
    fun leavesNoSpaceBesideItInARow() = runComposeUiTest {
        setContent {
            KuiTheme {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    KuiContextMenu(items = {}) { Box(Modifier.size(100.dp)) }
                    Box(Modifier.size(10.dp).testTag("next"))
                }
            }
        }
        onNodeWithTag("next").assertLeftPositionInRootIsEqualTo(120.dp)
    }
}
