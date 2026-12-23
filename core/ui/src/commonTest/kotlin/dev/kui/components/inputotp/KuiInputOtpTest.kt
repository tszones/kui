package dev.kui.components.inputotp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import dev.kui.TestWindow
import dev.kui.boundsOnScreen
import dev.kui.drawnColors
import dev.kui.isCloseTo
import dev.kui.readUntil
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiInputOtpTest {

    private val colors = KuiThemeDefaults.lightColors
    private var code by mutableStateOf("")
    private val completed = mutableListOf<String>()

    private fun ComposeUiTest.setPage(
        length: Int = 6,
        groupSize: Int = length,
        enabled: Boolean = true,
        isError: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        sizes: KuiControlSizes = KuiControlSizes.Default,
        accepts: ((Char) -> Boolean)? = null,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(colors = colors, motion = KuiMotion(fastMillis = 0, baseMillis = 0), controlSizes = sizes) {
                KuiInputOtp(
                    value = code,
                    onValueChange = { code = it },
                    modifier = Modifier.testTag("code").semantics { contentDescription = "Code" },
                    length = length,
                    groupSize = groupSize,
                    enabled = enabled,
                    isError = isError,
                    errorDescription = "Wrong code",
                    accepts = accepts ?: { it in '0'..'9' },
                    onComplete = { completed += it },
                )
            }
        }
    }

    private fun ComposeUiTest.field() = onNodeWithTag("code")

    private fun ComposeUiTest.type(text: String) {
        field().performTextInput(text)
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key) {
        field().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.cursor() = field().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

    private fun ComposeUiTest.put(cursor: Int) {
        field().performTextInputSelection(TextRange(cursor))
        waitForIdle()
    }

    // Typing

    @Test
    fun typingFillsTheCellsAndReportsTheWholeCodeOnce() = runComposeUiTest {
        setPage()
        for (digit in "123456") type("$digit")
        assertEquals("123456", code)
        assertEquals(listOf("123456"), completed)
    }

    @Test
    fun otherCharactersAreLeftOut() = runComposeUiTest {
        setPage()
        type("a")
        assertEquals("", code)
        type("1")
        type("-")
        type("٣")
        assertEquals("1", code)
        assertEquals(TextRange(1), cursor())
    }

    @Test
    fun lettersCanBeAllowed() = runComposeUiTest {
        setPage(length = 4, accepts = Char::isLetterOrDigit)
        type("a7-Bc")
        assertEquals("a7Bc", code)
    }

    @Test
    fun backspaceDeletesAndTypingGoesOn() = runComposeUiTest {
        setPage()
        type("123456")
        press(Key.Backspace)
        press(Key.Backspace)
        assertEquals("1234", code)
        type("9")
        assertEquals("12349", code)
        assertEquals(1, completed.size)
        type("9")
        assertEquals(listOf("123456", "123499"), completed)
    }

    @Test
    fun typingInTheMiddleReplacesTheCharacterThere() = runComposeUiTest {
        code = "123456"
        setPage()
        put(cursor = 2)
        type("9")
        assertEquals("129456", code)
        assertEquals(TextRange(3), cursor())
        put(cursor = 2)
        press(Key.Backspace)
        assertEquals("19456", code)
        assertEquals(TextRange(1), cursor())
    }

    @Test
    fun typingAtTheEndOfAFullCodeReplacesTheLastCharacter() = runComposeUiTest {
        code = "123456"
        setPage()
        put(cursor = 6)
        type("7")
        assertEquals("123457", code)
    }

    /** What a browser reports for one typed character: the whole text, with the character in it. */
    @Test
    fun typingReplacesAlsoWhenTheKeyboardSendsTheWholeText() = runComposeUiTest {
        fun send(text: String) {
            field().performTextReplacement(text)
            waitForIdle()
        }
        code = "1234"
        setPage()
        put(cursor = 2)
        send("12734")
        assertEquals("1274", code)
        assertEquals(TextRange(3), cursor())
        send("12744")
        assertEquals("1274", code)
        assertEquals(TextRange(4), cursor())
        send("127456")
        assertEquals("127456", code)
        send("1274568")
        assertEquals("127458", code)
        assertEquals(TextRange(6), cursor())
        send("12745")
        assertEquals("12745", code)
        put(cursor = 1)
        send("19876542745")
        assertEquals("987654", code)
    }

    // Pasting

    @Test
    fun aPastedCodeReplacesEverything() {
        val pasted = listOf("987654", "987-654", " 987 654 ", "Your code is 987654. It is valid for 10 minutes.", "98765432")
        for (text in pasted) runComposeUiTest {
            code = "12"
            completed.clear()
            setPage()
            put(cursor = 1)
            type(text)
            assertEquals("987654", code, "after pasting \"$text\"")
            assertEquals(TextRange(6), cursor())
            assertEquals(listOf("987654"), completed)
        }
    }

    @Test
    fun aPartOfACodeGoesWhereTheCursorIs() = runComposeUiTest {
        code = "1234"
        setPage()
        put(cursor = 2)
        type("88")
        assertEquals("1288", code)
    }

    @Test
    fun aRejectedCodeIsCleared() = runComposeUiTest {
        setPage()
        type("123456")
        runOnIdle { code = "" }
        waitForIdle()
        assertEquals(TextRange(0), cursor())
        type("1")
        assertEquals("1", code)
        assertEquals(1, completed.size)
    }

    // Cells

    @Test
    fun aTapGoesToTheCellAndNotPastTheText() = runComposeUiTest {
        code = "123"
        setPage(groupSize = 3)
        field().performTouchInput { click(Offset(36f + 10f, 18f)) }
        waitForIdle()
        assertEquals(TextRange(1), cursor())
        mainClock.advanceTimeBy(1000)
        field().performTouchInput { click(Offset(8f + 5 * 36f + 4f, 18f)) }
        waitForIdle()
        assertEquals(TextRange(3), cursor())
        type("4")
        assertEquals("1234", code)
    }

    @Test
    fun theActiveCellIsMarkedOnlyWithFocus() = runComposeUiTest {
        code = "12"
        setPage()
        fun mark() = field().drawnColors()[18][2 * 36]
        assertFalse(mark().isCloseTo(colors.ring))
        field().requestFocus()
        put(cursor = 2)
        assertTrue(readUntil({ it.isCloseTo(colors.ring) }) { mark() }.isCloseTo(colors.ring))
    }

    @Test
    fun cellsAreSquareAndGrowWithTheFont() = runComposeUiTest {
        setPage(groupSize = 3)
        val bounds = field().boundsOnScreen()
        assertEquals(36f, (bounds.bottom - bounds.top).value)
        assertEquals(6 * 36f + 8f, (bounds.right - bounds.left).value)
    }

    @Test
    fun largeTextFits() = runComposeUiTest {
        code = "888888"
        setPage(fontScale = 2f, sizes = KuiControlSizes.Touch)
        val bounds = field().boundsOnScreen()
        // Android enlarges large text less than small text.
        val line = with(Density(1f, fontScale = 2f)) { 24.sp.toDp() }
        assertTrue(bounds.bottom - bounds.top >= line, "${bounds.bottom - bounds.top} high, and a line is $line")
        assertTrue((bounds.right - bounds.left).value <= 360f, "${bounds.right - bounds.left} wide")
    }

    @Test
    fun theFirstCharacterIsOnTheLeftAlsoFromRightToLeft() = runComposeUiTest {
        code = "1"
        setPage(direction = LayoutDirection.Rtl)
        field().performTouchInput { click(Offset(5f, 18f)) }
        waitForIdle()
        assertEquals(TextRange(0), cursor())
    }

    // Screen readers and autofill

    @Test
    fun isOneFieldForScreenReadersAndAutofill() = runComposeUiTest {
        code = "123"
        setPage(isError = true)
        field()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Code")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentType, ContentType.SmsOtpCode))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Wrong code"))
        assertEquals("123", field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        // Not the characters in the cells as well.
        assertTrue(SemanticsProperties.Text !in field().fetchSemanticsNode().config)
    }

    @Test
    fun aDisabledFieldCannotBeEdited() = runComposeUiTest {
        setPage(enabled = false)
        field().assertIsNotEnabled()
    }
}
