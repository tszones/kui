package dev.kui.components.select

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.boundsOnScreen
import dev.kui.components.field.KuiField
import dev.kui.components.input.KuiInput
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiSelectTest {

    private var value by mutableStateOf<String?>(null)
    private var changes = 0

    private val cities: KuiSelectScope<String>.() -> Unit = {
        label("Europe")
        item("paris", "Paris")
        item("porto", "Porto", enabled = false)
        item("rome", "Rome")
        separator()
        label("America")
        item("lima", "Lima")
    }

    private fun ComposeUiTest.setPage(
        enabled: Boolean = true,
        isError: Boolean = false,
        at: Alignment = Alignment.TopStart,
        state: KuiSelectState = KuiSelectState(),
        listModifier: Modifier = Modifier,
        listPadding: Dp = 4.dp,
        content: KuiSelectScope<String>.() -> Unit = cities,
    ) = setContent {
        KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
            Box(Modifier.fillMaxSize()) {
                KuiSelect(
                    value = value,
                    onValueChange = { value = it; changes++ },
                    modifier = Modifier.align(at).width(200.dp).testTag("select").semantics { contentDescription = "City" },
                    enabled = enabled,
                    isError = isError,
                    errorDescription = "Choose a city",
                    placeholder = "Choose",
                    state = state,
                    listModifier = listModifier,
                    listPadding = PaddingValues(listPadding),
                    content = content,
                )
            }
        }
    }

    private fun ComposeUiTest.select() = onNodeWithTag("select")

    private fun ComposeUiTest.press(key: Key, popup: Boolean = false) {
        (if (popup) onNode(isPopup()) else select()).performKeyInput { pressKey(key) }
        waitForIdle()
    }

    /** An option of the open list. The select itself shows the text of the chosen one, too. */
    private fun ComposeUiTest.option(text: String) =
        onNode(hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))

    private fun ComposeUiTest.assertClosed() = onNode(isPopup()).assertDoesNotExist()

    private fun says(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    // Closed

    @Test
    fun showsThePlaceholderAndThenTheChosenOption() = runComposeUiTest {
        setPage()
        select().assert(says("Choose"))
        runOnIdle { value = "rome" }
        waitForIdle()
        select().assert(says("Rome"))
    }

    @Test
    fun arrowsChangeTheValueWithoutOpening() = runComposeUiTest {
        setPage()
        select().focusFromKeyboard()
        press(Key.DirectionDown)
        assertEquals("paris", value)
        press(Key.DirectionDown)
        assertEquals("rome", value, "skips a disabled option")
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        assertEquals("lima", value, "stops at the end")
        assertEquals(3, changes)
        press(Key.DirectionUp)
        assertEquals("rome", value)
        press(Key.MoveHome)
        assertEquals("paris", value)
        press(Key.MoveEnd)
        assertEquals("lima", value)
        assertClosed()
    }

    @Test
    fun aLetterChangesTheValueWithoutOpening() = runComposeUiTest {
        setPage()
        select().focusFromKeyboard()
        press(Key.R)
        assertEquals("rome", value)
        assertClosed()
    }

    @Test
    fun enterSpaceAndAltDownOpenAtTheChosenOption() {
        for (key in listOf(Key.Enter, Key.Spacebar, Key.DirectionDown)) runComposeUiTest {
            value = "rome"
            setPage()
            select().focusFromKeyboard()
            select().performKeyInput {
                if (key == Key.DirectionDown) withKeyDown(Key.AltLeft) { pressKey(key) } else pressKey(key)
            }
            waitForIdle()
            option("Rome").assertIsFocused().assertIsSelected()
            assertEquals("rome", value)
        }
    }

    @Test
    fun aDisabledSelectDoesNothing() = runComposeUiTest {
        setPage(enabled = false)
        select().assertIsNotEnabled()
        select().performMouseInput { click() }
        select().performTouchInput { click() }
        waitForIdle()
        assertClosed()
    }

    // Open

    @Test
    fun theKeyboardChoosesAndReturnsToTheSelect() = runComposeUiTest {
        value = "paris"
        setPage()
        select().focusFromKeyboard()
        press(Key.Enter)
        press(Key.DirectionDown, popup = true)
        option("Rome").assertIsFocused()
        assertEquals("paris", value)
        press(Key.Enter, popup = true)
        assertEquals("rome", value)
        assertClosed()
        select().assertIsFocused()
    }

    @Test
    fun choosingTheSameOptionAgainOnlyCloses() = runComposeUiTest {
        value = "paris"
        setPage()
        select().performTouchInput { click() }
        waitForIdle()
        option("Rome").assertIsDisplayed()
        select().assert(says("Paris"))
        onNode(isPopup()).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertClosed()
        assertEquals(0, changes)
    }

    @Test
    fun aTapChoosesButNotADisabledOption() = runComposeUiTest {
        setPage()
        select().performTouchInput { click() }
        waitForIdle()
        option("Porto").performTouchInput { click() }
        waitForIdle()
        assertEquals(null, value)
        option("Lima").performTouchInput { click() }
        waitForIdle()
        assertEquals("lima", value)
        assertClosed()
    }

    @Test
    fun pressDragAndReleaseChooses() = runComposeUiTest {
        setPage()
        select().performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        val from = select().boundsOnScreen()
        val to = option("Rome").boundsOnScreen()
        val way = with(density) {
            Offset(0f, ((to.top + to.bottom) / 2 - (from.top + from.bottom) / 2).toPx())
        }
        select().performMouseInput {
            moveBy(way / 2f)
            moveBy(way / 2f)
            release()
        }
        waitForIdle()
        assertEquals("rome", value)
        assertClosed()
    }

    // Long lists

    private val numbers: KuiSelectScope<String>.() -> Unit = {
        repeat(1000) { item("$it", "Number $it") }
    }

    @Test
    fun aLongListOpensAtTheChosenOption() = runComposeUiTest {
        value = "500"
        setPage(content = numbers)
        select().performTouchInput { click() }
        waitForIdle()
        option("Number 498").assertIsDisplayed()
        option("Number 505").assertIsDisplayed()
        option("Number 0").assertDoesNotExist()
    }

    @Test
    fun theChosenOptionIsMarkedAndTheKeysGoOnFromThere() = runComposeUiTest {
        value = "500"
        setPage(content = numbers)
        select().performMouseInput { click() }
        waitForIdle()
        // The mouse is still on the select, not on an option.
        select().performMouseInput { moveBy(Offset(3f, 0f)) }
        waitForIdle()
        option("Number 500").assertIsFocused()
        press(Key.DirectionDown, popup = true)
        option("Number 501").assertIsFocused()
    }

    @Test
    fun theLastOptionKeepsItsDistanceToTheEdge() = runComposeUiTest {
        value = "0"
        setPage(listModifier = Modifier.testTag("list"), content = numbers)
        select().focusFromKeyboard()
        press(Key.Enter)
        press(Key.MoveEnd, popup = true)
        val below = onNodeWithTag("list").boundsOnScreen().bottom - option("Number 999").boundsOnScreen().bottom
        assertTrue(abs(below.value - 4f) <= 1f, "$below below the last option")
    }

    @Test
    fun theKeyboardReachesOptionsThatAreFarAway() = runComposeUiTest {
        value = "0"
        setPage(content = numbers)
        select().focusFromKeyboard()
        press(Key.Enter)
        press(Key.MoveEnd, popup = true)
        option("Number 999").assertIsFocused().assertIsDisplayed()
        press(Key.MoveHome, popup = true)
        option("Number 0").assertIsFocused().assertIsDisplayed()
        repeat(40) { press(Key.DirectionDown, popup = true) }
        option("Number 40").assertIsFocused().assertIsDisplayed()
    }

    @Test
    fun isAsWideAsTheControlOrTheLongestOption() = runComposeUiTest {
        var texts by mutableStateOf(listOf("A", "B"))
        setPage { texts.forEach { item(it, it) } }
        select().performTouchInput { click() }
        waitForIdle()
        val row = option("A").boundsOnScreen()
        assertTrue(abs((row.right - row.left).value - 192f) <= 1f, "the row is ${row.right - row.left} wide")

        texts = listOf("A", "An option that is much longer than its control")
        waitForIdle()
        val wide = option(texts[1]).boundsOnScreen()
        assertTrue(wide.right - wide.left > 250.dp)
        assertTrue(wide.bottom - wide.top <= 33.dp, "the text fits on one line")
    }

    @Test
    fun codeOpensAndClosesAndSeesTheScrollPosition() = runComposeUiTest {
        value = "500"
        val state = KuiSelectState(open = true)
        setPage(state = state, content = numbers)
        waitForIdle()
        option("Number 500").assertIsDisplayed()
        assertTrue(assertNotNull(state.listState).firstVisibleItemIndex in 480..500)
        option("Number 500").performClick()
        waitForIdle()
        assertClosed()
        assertFalse(state.open)
        assertNull(state.listState)
        runOnIdle { state.open = true }
        waitForIdle()
        option("Number 500").assertIsDisplayed()
        runOnIdle { state.open = false }
        waitForIdle()
        assertClosed()
    }

    @Test
    fun codeDoesNotOpenADisabledSelect() = runComposeUiTest {
        val state = KuiSelectState(open = true)
        setPage(enabled = false, state = state)
        waitForIdle()
        assertClosed()
        assertFalse(state.open)
    }

    @Test
    fun theWidthAndPaddingOfTheListCanBeSet() = runComposeUiTest {
        setPage(state = KuiSelectState(open = true), listModifier = Modifier.width(320.dp).testTag("list"), listPadding = 10.dp)
        waitForIdle()
        val list = onNodeWithTag("list").boundsOnScreen()
        val row = option("Lima").boundsOnScreen()
        assertTrue(abs((list.right - list.left).value - 320f) <= 1f, "${list.right - list.left} wide")
        assertTrue(abs((row.right - row.left).value - 300f) <= 1f, "the row is ${row.right - row.left} wide")
        assertTrue(abs((list.bottom - row.bottom).value - 10f) <= 1f, "${list.bottom - row.bottom} below")
    }

    // Look and screen readers

    @Test
    fun isAsHighAsAnInput() = runComposeUiTest {
        setContent {
            KuiTheme(colors = KuiThemeDefaults.lightColors) {
                Column {
                    KuiInput("", {}, Modifier.testTag("input"))
                    KuiSelect<String>(null, {}, Modifier.testTag("select"), placeholder = "Choose") { item("a", "A") }
                }
            }
        }
        val input = onNodeWithTag("input").boundsOnScreen()
        val select = select().boundsOnScreen()
        assertEquals(input.bottom - input.top, select.bottom - select.top)
        assertEquals(input.right - input.left, select.right - select.left)
    }

    @Test
    fun tellsScreenReadersNameValueErrorAndState() = runComposeUiTest {
        value = "rome"
        setPage(isError = true)
        select()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("City")))
            .assert(says("Rome"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Choose a city"))
            .performSemanticsAction(SemanticsActions.Expand)
        waitForIdle()
        option("Rome").assertIsSelected()
        option("Porto").assertIsNotEnabled().assertHasNoClickAction()
        select().performSemanticsAction(SemanticsActions.Collapse)
        waitForIdle()
        assertClosed()
    }

    @Test
    fun aFieldGivesItItsNameAndError() = runComposeUiTest {
        setContent {
            KuiTheme {
                KuiField("Fruit", error = "Pick one") { field ->
                    KuiSelect<String>(value = null, onValueChange = {}, modifier = field, isError = true) {
                        item("apple", "Apple")
                    }
                }
            }
        }
        val select = onNodeWithContentDescription("Fruit").fetchSemanticsNode().config
        assertEquals("Pick one", select[SemanticsProperties.Error])
    }

    @Test
    fun leavesNoSpaceBesideItInARow() = runComposeUiTest {
        setContent {
            KuiTheme {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    KuiSelect("rome", {}, Modifier.width(100.dp), content = cities)
                    Box(Modifier.size(10.dp).testTag("next"))
                }
            }
        }
        onNodeWithTag("next").assertLeftPositionInRootIsEqualTo(120.dp)
    }
}
