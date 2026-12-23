package dev.kui.components.monthpicker

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.components.calendar.KuiMonth
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class KuiMonthPickerTest {

    private val thisMonth = KuiMonth(2026, 12)

    private var month: KuiMonth? by mutableStateOf(null)
    private var error: String? = null

    private fun ComposeUiTest.set(content: @Composable () -> Unit) = setContent {
        TestWindow {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                Column(Modifier.fillMaxSize().background(KuiThemeDefaults.lightColors.background).padding(8.dp)) {
                    content()
                    Box(Modifier.size(8.dp).testTag("elsewhere").focusable())
                }
            }
        }
    }

    private fun ComposeUiTest.field() = onNodeWithTag("field")

    /** Not with Tab, which goes nowhere on an Android device that is touched. */
    private fun ComposeUiTest.leave() {
        onNodeWithTag("elsewhere").focusFromKeyboard()
        waitForIdle()
    }

    private fun ComposeUiTest.text(): String {
        waitForIdle()
        return field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    }

    /** Types as someone does, and ends with Enter. */
    private fun ComposeUiTest.enter(text: String) {
        field().performTextClearance()
        field().performTextInput(text)
        field().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
    }

    private fun ComposeUiTest.press(a: Key, b: Key? = null, c: Key? = null, d: Key? = null, e: Key? = null) {
        for (key in listOfNotNull(a, b, c, d, e)) {
            onAllNodes(isFocused()).onLast().performKeyInput { pressKey(key) }
            waitForIdle()
        }
    }

    private fun ComposeUiTest.open(button: String) {
        onNodeWithContentDescription(button, useUnmergedTree = true).performMouseInput { click() }
        waitForIdle()
    }

    private fun ComposeUiTest.isOpen(): Boolean {
        waitForIdle()
        return onAllNodesWithContentDescription("Next year").fetchSemanticsNodes().isNotEmpty()
    }

    @Composable
    private fun Picker(min: KuiMonth = KuiMonth.Min, max: KuiMonth = KuiMonth.Max, pattern: String = "MM/yyyy") = KuiMonthPicker(
        value = month,
        onValueChange = { month = it },
        thisMonth = thisMonth,
        modifier = Modifier.width(200.dp).testTag("field"),
        onErrorChange = { error = it },
        min = min,
        max = max,
        pattern = pattern,
    )

    @Test
    fun typing() = runComposeUiTest {
        set { Picker() }
        for (text in listOf("3/2027", "03/27", "0327", "032027", "2027-03")) {
            month = null
            enter(text)
            assertEquals(KuiMonth(2027, 3), month, text)
            assertEquals("03/2027", text())
        }
        for (text in listOf("13/2027", "2027", "3", "3/3/2027", "00/2027")) {
            enter(text)
            assertNull(month, text)
        }
        leave()
        assertEquals("Write the month as MM/YYYY", error)
    }

    @Test
    fun theDateOfACard() = runComposeUiTest {
        set { Picker(min = thisMonth, pattern = "MM/yy") }
        field().performTextInput("0329")
        // Four digits are all there are, so there is no need to leave the field.
        assertEquals("03/29", text())
        assertEquals(KuiMonth(2029, 3), month)
        leave()
        assertEquals("03/29", text())
        enter("11/26")
        leave()
        assertNull(month)
        assertEquals("This month is not available", error)
    }

    @Test
    fun picking() = runComposeUiTest {
        set { Picker(min = thisMonth, max = KuiMonth(2028, 2)) }
        open("Open months")
        onNodeWithContentDescription("November 2026").assertIsNotEnabled()
        onNodeWithContentDescription("Next year").performClick()
        onNodeWithContentDescription("November 2027").assertIsEnabled()
        onNodeWithContentDescription("Next year").performClick()
        onNodeWithContentDescription("Next year").assertIsNotEnabled()
        onNodeWithContentDescription("March 2028").assertIsNotEnabled()
        onNodeWithContentDescription("February 2028").performClick()
        assertEquals(false, isOpen())
        assertEquals("02/2028", text())
        assertEquals(KuiMonth(2028, 2), month)
        open("Open months")
        onNodeWithContentDescription("February 2028").assertIsSelected()
    }

    @Test
    fun pickingWithTheKeyboard() = runComposeUiTest {
        month = KuiMonth(2026, 11)
        set { Picker() }
        open("Open months")
        press(Key.DirectionDown, Key.Enter)
        assertEquals(KuiMonth(2027, 2), month)
        assertEquals(false, isOpen())
    }

    @Test
    fun yearsGoBackToMonths() = runComposeUiTest {
        set { Picker() }
        open("Open months")
        onNodeWithText("2026").performClick()
        onNodeWithText("2028").performClick()
        onNodeWithContentDescription("May 2028").performClick()
        waitForIdle()
        assertEquals(KuiMonth(2028, 5), month)
    }
}
