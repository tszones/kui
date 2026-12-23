package dev.kui.components.timepicker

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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.TestBack
import dev.kui.TestWindow
import dev.kui.components.calendar.KuiDateLocale
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class KuiTimePickerTest {

    private val english = KuiDateLocale()
    private val german = KuiDateLocale(timePattern = "HH:mm")

    private var time: KuiTime? by mutableStateOf(null)
    private var error: String? = null

    @Test
    fun everyMinuteIsReadAsItIsWritten() {
        for (locale in listOf(english, german, KuiDateLocale(timePattern = "ah:mm", amPm = listOf("\u4e0a\u5348", "\u4e0b\u5348")), KuiDateLocale(digits = "\u0660\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669"))) {
            for (minute in 0 until 24 * 60) {
                val time = KuiTime.ofMinute(minute)
                val text = locale.format(time)
                for (finished in listOf(true, false)) assertEquals(time, readTime(text, locale.amPm, locale.timePattern, finished), text)
                assertEquals(minute, time.minuteOfDay)
            }
        }
    }

    @Test
    fun wordsOfTheLanguageCanStayInATime() {
        val halves = listOf("a.m.", "p.m.")
        for ((pattern, text) in listOf("H:mm '\u0447'." to "9:30 \u0447.", "HH 'h' mm" to "09 h 30", "H:mm 'hod'." to "9:30 hod.", "a 'ga' h:mm" to "a.m. ga 9:30")) {
            assertEquals(text, KuiDateLocale(timePattern = pattern, amPm = halves).format(KuiTime(9, 30)))
            for (finished in listOf(true, false)) assertEquals(KuiTime(9, 30), readTime(text, halves, pattern, finished), text)
        }
        assertEquals(KuiTime(21, 0), readTime("ga 9p", halves, "a 'ga' h:mm", true))
        assertEquals(KuiTime(9, 30), readTime("9h30", halves, "HH:mm", false))
        assertNull(readTime("9:30 \u0447", halves, "HH:mm", true))
    }

    @Test
    fun writesMidnightAndNoon() {
        assertEquals("0:05", english.format(KuiTime(0, 5), "H:m"))
        assertEquals("12:00 AM", english.format(KuiTime(0, 0)))
        assertEquals("12:05 PM", english.format(KuiTime(12, 5)))
        assertEquals("00:00", german.format(KuiTime(0, 0)))
        assertEquals("24:00 0:30", english.format(KuiTime(0, 0), "k:mm") + " " + english.format(KuiTime(12, 30), "K:mm"))
        assertEquals("09:05", KuiTime(9, 5).toString())
        assertFailsWith<IllegalArgumentException> { KuiTime(24, 0) }
        assertFailsWith<IllegalArgumentException> { english.format(KuiTime(1, 0), "X") }
    }

    private fun read(text: String, finished: Boolean = true) = readTime(text, english.amPm, english.timePattern, finished)?.toString()

    @Test
    fun readsWhatPeopleType() {
        for (text in listOf("9:30", "9.30", "09:30", "930", "0930", "9:30 am", "9:30AM", "9 30 a", "9:30 a.m.")) assertEquals("09:30", read(text), text)
        for (text in listOf("21:30", "2130", "9:30 pm", "9:30p", "930pm", "21:30 PM")) assertEquals("21:30", read(text), text)
        assertEquals("21:00", read("9p"))
        assertEquals("00:00", read("12 am"))
        assertEquals("12:00", read("12 pm"))
        for (text in listOf("", "am", "24:00", "9:60", "9:3", "15:00 am", "1:2:3", "noon", "12345")) assertNull(read(text), text)
        // Someone who types 9:30 PM has typed 9:30 before.
        assertNull(read("9:30", finished = false))
        assertNull(read("9 p", finished = false))
        assertEquals("21:30", read("9:30 p", finished = false))
    }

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
        return onAllNodesWithContentDescription("Hours").fetchSemanticsNodes().isNotEmpty()
    }

    @Composable
    private fun Picker(
        locale: KuiDateLocale = english,
        step: Int = 1,
        min: KuiTime = KuiTime.Min,
        max: KuiTime = KuiTime.Max,
        isTimeEnabled: (KuiTime) -> Boolean = { true },
    ) = KuiTimePicker(
        value = time,
        onValueChange = { time = it },
        modifier = Modifier.width(200.dp).testTag("field"),
        onErrorChange = { error = it },
        step = step,
        min = min,
        max = max,
        isTimeEnabled = isTimeEnabled,
        locale = locale,
    )

    @Test
    fun typing() = runComposeUiTest {
        set { Picker() }
        enter("930p")
        assertEquals("9:30 PM", text())
        assertEquals(KuiTime(21, 30), time)
        enter("25:00")
        leave()
        assertNull(time)
        assertEquals("Write the time as 9:30 AM", error)
    }

    @Test
    fun aTimeBetweenTheStepsIsAnError() = runComposeUiTest {
        set { Picker(german, step = 15, min = KuiTime(8, 0), max = KuiTime(18, 0)) }
        enter("0910")
        leave()
        assertEquals("This time is not available", error)
        enter("0745")
        leave()
        assertEquals("This time is not available", error)
        enter("0915")
        leave()
        assertNull(error)
        assertEquals("09:15", text())
    }

    @Test
    fun picking() = runComposeUiTest {
        set { Picker(step = 15) }
        open("Open times")
        onNodeWithText("9").performScrollTo().performClick()
        assertEquals(KuiTime(9, 0), time)
        onNodeWithText("45").performClick()
        assertEquals(KuiTime(9, 45), time)
        onNodeWithText("PM").performClick()
        assertEquals(KuiTime(21, 45), time)
        onNodeWithText("PM").assertIsSelected()
        assertEquals(true, isOpen())
        back.press(this)
        assertEquals(false, isOpen())
        assertEquals("9:45 PM", text())
    }

    @Test
    fun theHalfCanBeChosenFirst() = runComposeUiTest {
        set { Picker(step = 30) }
        open("Open times")
        onNodeWithText("PM").performClick()
        assertNull(time)
        onNodeWithText("12").performClick()
        waitForIdle()
        assertEquals(KuiTime(12, 0), time)
    }

    @Test
    fun pickingWithTheKeyboard() = runComposeUiTest {
        time = KuiTime(9, 30)
        set { Picker(step = 15) }
        open("Open times")
        press(Key.DirectionDown, Key.DirectionRight, Key.DirectionUp, Key.DirectionRight, Key.DirectionDown)
        assertEquals(KuiTime(22, 15), time)
        // There is nothing below.
        press(Key.DirectionDown, Key.Enter)
        assertEquals(KuiTime(22, 15), time)
        assertEquals(false, isOpen())
    }

    @Test
    fun onlyTimesThatCanBeChosen() = runComposeUiTest {
        time = KuiTime(9, 0)
        set { Picker(german, step = 30, min = KuiTime(8, 30), max = KuiTime(17, 0), isTimeEnabled = { it.hour != 12 }) }
        open("Open times")
        onNodeWithText("07").assertIsNotEnabled()
        onNodeWithText("12").assertIsNotEnabled()
        // 8:00 is too early, so it becomes the closest one.
        onNodeWithText("08").performScrollTo().performClick()
        assertEquals(KuiTime(8, 30), time)
        // The first one is midnight, the second one the minute.
        onAllNodesWithText("00")[1].assertIsNotEnabled()
        // The arrow keys jump over noon.
        time = KuiTime(11, 0)
        waitForIdle()
        press(Key.DirectionDown)
        assertEquals(KuiTime(13, 0), time)
    }
}
