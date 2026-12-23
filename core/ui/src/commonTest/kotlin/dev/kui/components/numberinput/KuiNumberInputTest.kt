package dev.kui.components.numberinput

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import dev.kui.boundsOnScreen
import dev.kui.components.input.KuiInput
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiNumberInputTest {

    private var whole by mutableStateOf<Int?>(5)
    private var value by mutableStateOf<Double?>(1.0)
    private val reported = mutableListOf<Any?>()

    private fun ComposeUiTest.setWhole(
        range: IntRange = 0..20,
        step: Int = 1,
        enabled: Boolean = true,
        readOnly: Boolean = false,
        sizes: KuiControlSizes = KuiControlSizes.Default,
        adopt: (Int?) -> Int? = { it },
    ) = setContent {
        KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0), controlSizes = sizes) {
            Column(Modifier.width(240.dp)) {
                KuiNumberInput(
                    value = whole,
                    onValueChange = { reported += it; whole = adopt(it) },
                    modifier = Modifier.testTag("number").semantics { contentDescription = "Guests" },
                    range = range,
                    step = step,
                    enabled = enabled,
                    readOnly = readOnly,
                )
                KuiInput("", {}, Modifier.testTag("other"))
            }
        }
    }

    private fun ComposeUiTest.setDecimal(
        range: ClosedFloatingPointRange<Double> = 0.0..10_000.0,
        step: Double = 1.0,
        format: ((Double) -> String)? = null,
        parse: ((String) -> Double?)? = null,
    ) = setContent {
        KuiTheme(colors = KuiThemeDefaults.lightColors) {
            Column(Modifier.width(240.dp)) {
                val modifier = Modifier.testTag("number")
                val change: (Double?) -> Unit = { reported += it; value = it }
                if (format != null && parse != null) {
                    KuiNumberInput(value, change, modifier, range, step, format, parse)
                } else {
                    KuiNumberInput(value, change, modifier, range, step)
                }
                KuiInput("", {}, Modifier.testTag("other"))
            }
        }
    }

    private fun ComposeUiTest.field() = onNodeWithTag("number")

    private fun ComposeUiTest.plus() = onNodeWithContentDescription("Increase")

    private fun ComposeUiTest.minus() = onNodeWithContentDescription("Decrease")

    private fun ComposeUiTest.text(): String {
        waitForIdle()
        return field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    }

    private fun ComposeUiTest.enter(text: String) {
        field().performTextReplacement(text)
        waitForIdle()
    }

    private fun ComposeUiTest.leave() {
        onNodeWithTag("other").requestFocus()
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key, shift: Boolean = false) {
        field().performKeyInput { if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key) }
        waitForIdle()
    }

    // Typing

    @Test
    fun typingReportsNumbersInTheRangeAndLeavesTheRestUntilTheEnd() = runComposeUiTest {
        setWhole(range = 10..99)
        whole = 40
        waitForIdle()
        field().requestFocus()
        enter("7")
        assertEquals("7", text(), "may become 70")
        assertEquals(40, whole)
        enter("72")
        assertEquals(72, whole)
        enter("720")
        assertEquals(72, whole)
        assertEquals("720", text())
        leave()
        assertEquals(99, whole)
        assertEquals("99", text())
        assertEquals(listOf<Any?>(72, 99), reported)
    }

    @Test
    fun anUnfinishedNumberGoesBackToTheLastOne() = runComposeUiTest {
        setWhole(range = -20..20)
        field().requestFocus()
        enter("-")
        assertEquals("-", text())
        assertEquals(5, whole)
        leave()
        assertEquals("5", text())
        field().requestFocus()
        enter("-3")
        assertEquals(-3, whole)
        assertEquals(1, reported.size)
    }

    @Test
    fun anEmptyFieldIsNull() = runComposeUiTest {
        setWhole()
        field().requestFocus()
        enter("")
        assertEquals(null, whole)
        leave()
        assertEquals("", text())
        field().requestFocus()
        press(Key.DirectionUp)
        assertEquals(0, whole)
    }

    @Test
    fun lettersAreLeftOut() = runComposeUiTest {
        setWhole()
        field().requestFocus()
        field().performTextInput("a")
        assertEquals("5", text())
        assertEquals(5, whole)
    }

    @Test
    fun enterCorrectsTheNumber() {
        val ways = listOf<ComposeUiTest.() -> Unit>({ press(Key.Enter) }, { field().performImeAction() })
        for (way in ways) runComposeUiTest {
            whole = 5
            setWhole()
            field().requestFocus()
            enter("300")
            way()
            assertEquals("20", text())
            assertEquals(20, whole)
        }
    }

    @Test
    fun aNumberFromOutsideReplacesTheTextAndARejectedOneGoesBack() = runComposeUiTest {
        setWhole(adopt = { if (it == 13) whole else it })
        whole = 8
        assertEquals("8", text())
        assertEquals(0, reported.size)
        field().requestFocus()
        enter("13")
        assertEquals("8", text())
        enter("14")
        assertEquals("14", text())
    }

    // Keys and buttons

    @Test
    fun theArrowsAndPageKeysStepAndStopAtTheEnds() = runComposeUiTest {
        setWhole()
        field().requestFocus()
        val expected = listOf(Key.DirectionUp to 6, Key.DirectionDown to 5, Key.PageUp to 15, Key.PageUp to 20, Key.DirectionUp to 20, Key.PageDown to 10)
        for ((key, result) in expected) {
            press(key)
            assertEquals(result, whole, "after $key")
            assertEquals("$result", text())
        }
        press(Key.DirectionDown, shift = true)
        assertEquals(0, whole)
    }

    @Test
    fun aStepGoesOnFromWhatIsTyped() = runComposeUiTest {
        setWhole(range = 10..99)
        whole = 50
        waitForIdle()
        field().requestFocus()
        enter("200")
        press(Key.DirectionDown)
        assertEquals(99, whole)
        enter("30")
        press(Key.DirectionDown)
        assertEquals(29, whole)
    }

    @Test
    fun theButtonsStepAndAreOffAtTheEnds() = runComposeUiTest {
        whole = 19
        setWhole()
        plus().performTouchInput { click() }
        assertEquals("20", text())
        plus().assertIsNotEnabled()
        mainClock.advanceTimeBy(1000)
        plus().performTouchInput { click() }
        assertEquals("20", text())
        field().assertIsNotFocused()
        minus().assertIsEnabled().performMouseInput { click() }
        assertEquals("19", text())
        field().assertIsFocused()
        plus().assertIsEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("20", text())
    }

    @Test
    fun quickTapsOnAButtonDoNotOpenTheKeyboard() = runComposeUiTest {
        setWhole()
        repeat(3) { plus().performTouchInput { click() } }
        assertEquals("8", text())
        field().assertIsNotFocused()
    }

    @Test
    fun aHeldButtonRepeatsUntilTheEnd() = runComposeUiTest {
        setWhole()
        plus().performTouchInput { down(center) }
        mainClock.advanceTimeBy(300)
        assertEquals(5, whole)
        mainClock.advanceTimeBy(400)
        val soon = whole!!
        assertTrue(soon in 8..13, "after 700ms: $soon")
        mainClock.advanceTimeBy(3000)
        assertEquals(20, whole)
        plus().performTouchInput { up() }
        assertEquals("20", text())
        // Otherwise it is a double tap, see quickTapsOnAButtonDoNotOpenTheKeyboard.
        mainClock.advanceTimeBy(1000)
        plus().performTouchInput { down(center) }
        mainClock.advanceTimeBy(1000)
        assertEquals(20, whole)
        plus().performTouchInput { up() }
        whole = 5
        mainClock.advanceTimeBy(1000)
        minus().performTouchInput { down(center); advanceEventTime(50); up() }
        mainClock.advanceTimeBy(2000)
        assertEquals("4", text(), "a short press counts once")
    }

    @Test
    fun aDisabledOrReadOnlyFieldDoesNotStep() = runComposeUiTest {
        setWhole(readOnly = true)
        field().requestFocus()
        press(Key.DirectionUp)
        assertEquals(5, whole)
        plus().assertDoesNotExist()
    }

    @Test
    fun aDisabledFieldHasDisabledButtons() = runComposeUiTest {
        setWhole(enabled = false)
        field().assertIsNotEnabled()
        plus().assertIsNotEnabled().performTouchInput { click() }
        assertEquals("5", text())
    }

    // Decimals

    @Test
    fun decimalsStayExact() = runComposeUiTest {
        value = 0.0
        setDecimal(step = 0.1)
        field().requestFocus()
        for (expected in listOf("0.1", "0.2", "0.3", "0.4", "0.5", "0.6", "0.7", "0.8", "0.9", "1", "1.1")) {
            press(Key.DirectionUp)
            assertEquals(expected, text())
        }
        enter("2,25")
        assertEquals(2.25, value)
        press(Key.DirectionDown)
        assertEquals(2.15, value)
    }

    @Test
    fun veryLargeAndSmallNumbersAreWrittenOut() = runComposeUiTest {
        setDecimal(range = -1e12..1e12)
        for ((number, written) in listOf(12_500_000.0 to "12500000", 0.0004 to "0.0004", -123_456_789.5 to "-123456789.5", 1e10 to "10000000000")) {
            value = number
            assertEquals(written, text())
        }
    }

    @Test
    fun theAppDecidesHowNumbersAreWritten() = runComposeUiTest {
        value = 1234.0
        setDecimal(
            step = 100.0,
            format = { number ->
                val cents = round(number * 100).toLong()
                "${cents / 100}".reversed().chunked(3).joinToString(".").reversed() + "," + "${cents % 100}".padStart(2, '0')
            },
            parse = { it.replace(".", "").replace(',', '.').toDoubleOrNull() },
        )
        assertEquals("1.234,00", text())
        field().requestFocus()
        press(Key.DirectionUp)
        assertEquals("1.334,00", text())
        enter("2500,5")
        assertEquals(2500.5, value)
        assertEquals("2500,5", text(), "not while typing")
        leave()
        assertEquals("2.500,50", text())
        // More digits than are written. Nothing was typed, so the number stays.
        reported.clear()
        value = 10.999
        assertEquals("11,00", text())
        field().requestFocus()
        leave()
        assertEquals(10.999, value)
        assertEquals(0, reported.size)
    }

    @Test
    fun isAsHighAsAnInput() {
        for (sizes in listOf(KuiControlSizes.Default, KuiControlSizes.Touch)) runComposeUiTest {
            setWhole(sizes = sizes)
            val number = field().boundsOnScreen()
            val other = onNodeWithTag("other").boundsOnScreen()
            assertEquals(other.bottom - other.top, number.bottom - number.top)
            val plus = plus().boundsOnScreen()
            assertTrue(plus.bottom - plus.top >= sizes.medium - 0.5.dp && plus.right <= number.right)
        }
    }
}
