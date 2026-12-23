package dev.kui.components.datepicker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescriptionExactly
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import dev.kui.TestBack
import dev.kui.TestWindow
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.calendar.KuiDate
import dev.kui.components.calendar.KuiDateLocale
import dev.kui.components.calendar.KuiWeekday
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class KuiDatePickerTest {

    private val today = KuiDate(2026, 12, 23)
    private val us = "MM/dd/yyyy"

    private var date: KuiDate? by mutableStateOf(null)
    private var error: String? = null
    private val reported = mutableListOf<KuiDate?>()

    private fun read(text: String, pattern: String = us, latest: Int? = 2046) = readDates(text, pattern, 1, latest)?.single()?.toString()

    @Test
    fun readsDatesInTheOrderOfTheLanguage() {
        for (text in listOf("12/23/2026", "12.23.2026", "12 23 2026", "12232026", " 12-23-26 ", "122326", "2026-12-23", "2026/12/23")) {
            assertEquals("2026-12-23", read(text), text)
        }
        for (text in listOf("23.12.2026", "23/12/26", "23122026", "2026-12-23")) assertEquals("2026-12-23", read(text, "d.M.y"), text)
        for (text in listOf("2026/12/23", "20261223", "26-12-23", "261223")) assertEquals("2026-12-23", read(text, "y/MM/dd"), text)
        assertEquals("2026-03-05", read("2026/5/3", "y/d/M"))
        // With the digits and marks of Arabic.
        assertEquals("2026-12-23", read("\u0662\u0663\u200f/\u0661\u0662\u200f/\u0662\u0660\u0662\u0666", "d\u200f/M\u200f/y"))
        assertEquals("2026-01-02", read("1/2/2026"))
    }

    @Test
    fun aMonthIsWrittenAsADateWithoutTheDay() {
        for ((date, month) in listOf(us to "MM/yyyy", "dd.MM.y" to "MM.y", "y/MM/dd" to "y/MM", "y. M. d." to "y. M.", "d.M.y 'a'." to "M.y' a.'")) {
            assertEquals(month, KuiDateLocale(inputPattern = date).inputMonthPattern, date)
        }
    }

    @Test
    fun readsNothingElse() {
        for (text in listOf("", "/", "12", "12/23", "12/23/202", "12/23/20261", "02/30/2026", "13/01/2026", "0/1/2026", "12/23/2026 5", "tomorrow", "1223202", "99999999999/1/2026")) {
            assertNull(read(text), text)
        }
        assertNull(read("02/29/2026"))
        assertEquals("2028-02-29", read("02/29/2028"))
        assertEquals("0001-01-01", read("01/01/0001"))
        assertEquals("9999-12-31", read("12/31/9999"))
        assertNull(read("01/01/0000"))
    }

    @Test
    fun twoDigitsAreAYearNotFarAhead() {
        assertEquals("2046-01-01", read("1/1/46"))
        assertEquals("1947-01-01", read("1/1/47"))
        assertEquals("1985-01-01", read("1/1/85"))
        // For a birthday no year is ahead.
        assertEquals("1930-01-01", read("1/1/30", latest = latestYear(today, today)))
        // Someone who types 2026 has typed 20 before.
        assertNull(read("12/23/20", latest = null))
        assertNull(read("122320", latest = null))
    }

    /** The test window does nothing with Escape itself. */
    private val back = TestBack()

    private fun ComposeUiTest.set(content: @Composable () -> Unit) = setContent {
        back.Provide { TestWindow {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                Column(Modifier.fillMaxSize().background(KuiThemeDefaults.lightColors.background).padding(8.dp).verticalScroll(rememberScrollState())) {
                    KuiButton({}, Modifier.testTag("before")) { KuiButtonText("Before") }
                    content()
                }
            }
        } }
    }

    @Composable
    private fun Picker(
        min: KuiDate = KuiDate.Min,
        max: KuiDate = KuiDate.Max,
        enabled: Boolean = true,
        locale: KuiDateLocale = KuiDateLocale(),
        isDateEnabled: (KuiDate) -> Boolean = { true },
        onValueChange: (KuiDate?) -> Unit = { date = it },
    ) = KuiDatePicker(
        value = date,
        onValueChange = { reported += it; onValueChange(it) },
        today = today,
        modifier = Modifier.width(240.dp).testTag("field"),
        enabled = enabled,
        onErrorChange = { error = it },
        min = min,
        max = max,
        isDateEnabled = isDateEnabled,
        locale = locale,
    )

    private fun ComposeUiTest.field() = onNodeWithTag("field")

    private fun ComposeUiTest.text(): String {
        waitForIdle()
        return field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    }

    private fun ComposeUiTest.type(text: String) = field().performTextInput(text)

    /** Not with Tab, which goes nowhere on an Android device that is touched. */
    private fun ComposeUiTest.leave() {
        onNodeWithTag("before").focusFromKeyboard()
        waitForIdle()
        field().assertIsNotFocused()
    }

    private fun ComposeUiTest.isOpen(): Boolean {
        waitForIdle()
        return onAllNodesWithContentDescription("Next month").fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.openWithMouse() {
        onNodeWithContentDescription("Open calendar", useUnmergedTree = true).performMouseInput { click() }
        waitForIdle()
    }

    private fun ComposeUiTest.invalid(): String? = field().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error)

    @Test
    fun typingADate() = runComposeUiTest {
        set { Picker() }
        type("12/3")
        waitForIdle()
        assertNull(date)
        type("1/2026")
        waitForIdle()
        assertEquals(KuiDate(2026, 12, 31), date)
        // While typing, 12/3 is no date and nothing was reported.
        assertEquals(listOf<KuiDate?>(KuiDate(2026, 12, 31)), reported.toList())
        assertEquals("12/31/2026", text())
        leave()
        assertNull(error)
        assertNull(invalid())
    }

    @Test
    fun leavingTheFieldCompletesTheDate() = runComposeUiTest {
        set { Picker() }
        type("1.2.27")
        waitForIdle()
        assertNull(date)
        leave()
        assertEquals(KuiDate(2027, 1, 2), date)
        assertEquals("01/02/2027", text())
    }

    @Test
    fun enterCompletesTheDate() = runComposeUiTest {
        set { Picker() }
        type("1/2/27")
        field().performKeyInput { pressKey(Key.Enter) }
        assertEquals("01/02/2027", text())
        assertEquals(KuiDate(2027, 1, 2), date)
    }

    @Test
    fun eightDigitsAreEnough() = runComposeUiTest {
        set { Picker() }
        type("12232026")
        assertEquals("12/23/2026", text())
        assertEquals(today, date)
    }

    @Test
    fun aTextThatIsNoDateStaysAndIsAnError() = runComposeUiTest {
        date = today
        set { Picker() }
        assertEquals("12/23/2026", text())
        field().performTextClearance()
        type("02/30/2026")
        waitForIdle()
        assertNull(date)
        // Not while it is being typed.
        assertNull(error)
        leave()
        assertEquals("02/30/2026", text())
        assertEquals("Write the date as MM/DD/YYYY", error)
        assertEquals("Write the date as MM/DD/YYYY", invalid())

        field().performTextClearance()
        leave()
        assertNull(error)
        assertNull(date)
    }

    @Test
    fun aDateThatIsOffIsAnError() = runComposeUiTest {
        set { Picker(min = today, isDateEnabled = { it.weekday != KuiWeekday.Sunday }) }
        type("12/22/2026")
        leave()
        assertEquals("This date is not available", error)
        field().performTextClearance()
        type("12/27/2026")
        leave()
        assertEquals("This date is not available", error)
        assertNull(date)
        field().performTextClearance()
        type("12/28/2026")
        leave()
        assertNull(error)
        assertEquals(KuiDate(2026, 12, 28), date)
    }

    @Test
    fun aCallerThatAlwaysHasADateKeepsIt() = runComposeUiTest {
        date = today
        set { Picker(onValueChange = { if (it != null) date = it }) }
        field().performTextClearance()
        type("12/2")
        // It does not come back in the middle of typing.
        assertEquals("12/2", text())
        leave()
        assertEquals("12/23/2026", text())
        assertNull(error)

        field().performTextClearance()
        type("12/2")
        waitForIdle()
        type("4/2026")
        leave()
        assertEquals(KuiDate(2026, 12, 24), date)
        assertEquals("12/24/2026", text())
    }

    @Test
    fun aValueFromOutsideIsShown() = runComposeUiTest {
        set { Picker() }
        type("no date")
        date = KuiDate(2027, 5, 6)
        assertEquals("05/06/2027", text())
        date = null
        assertEquals("", text())
        assertEquals(emptyList(), reported.toList())
    }

    @Test
    fun pickingWithTheMouse() = runComposeUiTest {
        date = KuiDate(2027, 2, 3)
        set { Picker() }
        openWithMouse()
        assertEquals(true, isOpen())
        onNodeWithContentDescription("Wednesday, February 3, 2027").assertIsSelected()
        onNodeWithContentDescription("Friday, February 5, 2027").performMouseInput { click() }
        assertEquals(false, isOpen())
        assertEquals(KuiDate(2027, 2, 5), date)
        assertEquals("02/05/2027", text())
    }

    @Test
    fun pickingWithTheKeyboard() = runComposeUiTest {
        set { Picker() }
        type("12/28/2026")
        field().performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.DirectionDown) } }
        assertEquals(true, isOpen())
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.Enter) }
        assertEquals(false, isOpen())
        assertEquals("01/04/2027", text())
        assertEquals(KuiDate(2027, 1, 4), date)
        field().assertIsFocused()
    }

    @Test
    fun escapeChangesNothing() = runComposeUiTest {
        date = today
        set { Picker() }
        openWithMouse()
        onAllNodes(isFocused()).onLast().performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        back.press(this)
        assertEquals(false, isOpen())
        assertEquals(today, date)
        assertEquals(emptyList(), reported.toList())
    }

    @Test
    fun aFingerOpensItWithoutTheKeyboard() = runComposeUiTest {
        set { Picker() }
        field().performTouchInput { click() }
        assertEquals(true, isOpen())
        field().assertIsNotFocused()
        // There is a field to type in as well.
        val inside = onNode(hasContentDescriptionExactly("Choose a date") and hasSetTextAction())
        inside.performTextInput("12242026")
        waitForIdle()
        assertEquals(KuiDate(2026, 12, 24), date)
        onNodeWithContentDescription("Thursday, December 24, 2026").assertIsSelected()
        onNodeWithContentDescription("Friday, December 25, 2026").performClick()
        assertEquals(false, isOpen())
        assertEquals("12/25/2026", text())
    }

    @Test
    fun disabled() = runComposeUiTest {
        date = today
        set { Picker(enabled = false) }
        onNodeWithContentDescription("Open calendar", useUnmergedTree = true).assertIsNotEnabled()
        field().performTouchInput { click() }
        assertEquals(false, isOpen())
        assertEquals("12/23/2026", text())
    }

    @Test
    fun otherLanguages() = runComposeUiTest {
        date = today
        set { Picker(locale = KuiDateLocale(inputPattern = "dd.MM.y", inputHint = "TT.MM.JJJJ")) }
        assertEquals("23.12.2026", text())
        field().performTextClearance()
        type("24.12.2026")
        waitForIdle()
        assertEquals(KuiDate(2026, 12, 24), date)
        assertEquals("DD.MM.YYYY", KuiDateLocale(inputPattern = "dd.MM.y").inputHint)
    }
}
