package dev.kui.components.daterangepicker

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
import dev.kui.TestBack
import dev.kui.TestWindow
import dev.kui.components.calendar.KuiDate
import dev.kui.components.calendar.KuiDateRange
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class KuiDateRangePickerTest {

    private val today = KuiDate(2026, 12, 23)
    private val lastWeek = KuiDateRange(KuiDate(2026, 12, 17), today)

    private var range: KuiDateRange? by mutableStateOf(null)
    private var error: String? = null

    /** The test window does nothing with Escape itself. */
    private val back = TestBack()

    private fun ComposeUiTest.set(content: @Composable () -> Unit) = setContent {
        back.Provide { TestWindow {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                Column(Modifier.fillMaxSize().background(KuiThemeDefaults.lightColors.background).padding(8.dp)) {
                    content()
                    Box(Modifier.size(8.dp).testTag("elsewhere").focusable())
                }
            }
        } }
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
        return onAllNodesWithContentDescription("Next month").fetchSemanticsNodes().isNotEmpty()
    }

    @Composable
    private fun Picker(
        max: KuiDate = KuiDate.Max,
        presets: List<KuiDateRangePreset> = emptyList(),
        isRangeEnabled: (KuiDateRange) -> Boolean = { true },
    ) = KuiDateRangePicker(
        value = range,
        onValueChange = { range = it },
        today = today,
        modifier = Modifier.width(300.dp).testTag("field"),
        onErrorChange = { error = it },
        max = max,
        isRangeEnabled = isRangeEnabled,
        presets = presets,
    )

    @Test
    fun typing() = runComposeUiTest {
        set { Picker() }
        for (text in listOf("12/17/2026 – 12/23/2026", "12/17/26 12/23/26", "2026-12-17/2026-12-23", "1217202612232026", "12/23/2026 - 12/17/2026")) {
            range = null
            enter(text)
            assertEquals(lastWeek, range, text)
            assertEquals("12/17/2026 – 12/23/2026", text())
        }
        enter("12/17/2026")
        assertNull(range)
        assertEquals("12/17/2026", text())
        // The error waits until the focus is elsewhere.
        assertNull(error)
        leave()
        assertEquals("Write the date as MM/DD/YYYY – MM/DD/YYYY", error)
    }

    @Test
    fun picking() = runComposeUiTest {
        set { Picker() }
        open("Open calendar")
        onNodeWithContentDescription("Friday, December 25, 2026").performMouseInput { click() }
        assertEquals(true, isOpen())
        assertNull(range)
        onNodeWithContentDescription("Monday, December 28, 2026").performMouseInput { click() }
        assertEquals(false, isOpen())
        assertEquals("12/25/2026 – 12/28/2026", text())
        assertEquals(KuiDateRange(KuiDate(2026, 12, 25), KuiDate(2026, 12, 28)), range)
    }

    @Test
    fun escapeFirstTakesBackTheClick() = runComposeUiTest {
        range = lastWeek
        set { Picker() }
        open("Open calendar")
        press(Key.DirectionDown, Key.Enter)
        assertEquals(true, isOpen())
        press(Key.Escape)
        assertEquals(true, isOpen())
        back.press(this)
        assertEquals(false, isOpen())
        assertEquals(lastWeek, range)
    }

    @Test
    fun presets() = runComposeUiTest {
        set {
            Picker(
                max = today,
                presets = listOf(
                    KuiDateRangePreset("Last 7 days", lastWeek),
                    KuiDateRangePreset("This month", today.yearMonth.run { KuiDateRange(firstDay, lastDay) }),
                ),
            )
        }
        open("Open calendar")
        // It ends after the last date.
        onNodeWithText("This month").assertIsNotEnabled()
        onNodeWithText("Last 7 days").assertIsEnabled().performClick()
        assertEquals(false, isOpen())
        assertEquals(lastWeek, range)
        assertEquals("12/17/2026 – 12/23/2026", text())
        open("Open calendar")
        onNodeWithText("Last 7 days").assertIsSelected()
    }

    @Test
    fun aRangeThatIsTooLongIsAnError() = runComposeUiTest {
        set { Picker(isRangeEnabled = { it.length <= 31 }) }
        enter("11/22/2026 – 12/23/2026")
        leave()
        assertNull(range)
        assertEquals("These dates are not available", error)
        enter("11/23/2026 – 12/23/2026")
        assertEquals(31, range?.length)
    }
}
