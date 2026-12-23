package dev.kui.components.combobox

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import dev.kui.TestBack
import dev.kui.boundsOnScreen
import dev.kui.focusFromKeyboard
import dev.kui.waitForSoftKeyboard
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
class KuiComboboxTest {

    private var value by mutableStateOf<String?>(null)
    private var values by mutableStateOf(emptySet<String>())
    private var loading by mutableStateOf(false)
    private val back = TestBack()

    private val europe = listOf("Paris", "Porto", "Rome")
    private val america = listOf("Lima", "Quito")

    private val cities: KuiComboboxScope<String>.(String) -> Unit = { query ->
        label("Europe")
        europe.filter { it.contains(query, ignoreCase = true) }.forEach { item(it, enabled = it != "Porto") }
        separator()
        label("America")
        america.filter { it.contains(query, ignoreCase = true) }.forEach { item(it) }
    }

    private fun ComposeUiTest.setPage(
        enabled: Boolean = true,
        isError: Boolean = false,
        at: Alignment = Alignment.TopStart,
        state: KuiComboboxState = KuiComboboxState(),
        listModifier: Modifier = Modifier,
        listMaxHeight: Dp = 320.dp,
        listPadding: Dp = 4.dp,
        content: KuiComboboxScope<String>.(String) -> Unit = cities,
    ) = setContent {
        back.Provide {
            KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                Box(Modifier.fillMaxSize()) {
                    KuiCombobox(
                        value = value,
                        onValueChange = { value = it },
                        modifier = Modifier.align(at).width(240.dp).testTag("combobox").semantics { contentDescription = "City" },
                        enabled = enabled,
                        isError = isError,
                        errorDescription = "Choose a city",
                        placeholder = "Choose",
                        searchPlaceholder = "Search cities",
                        emptyText = "Nothing found",
                        loading = loading,
                        loadingText = "Please wait",
                        state = state,
                        listModifier = listModifier.testTag("list"),
                        listMaxHeight = listMaxHeight,
                        listPadding = PaddingValues(listPadding),
                        content = content,
                    )
                }
            }
        }
    }

    private fun ComposeUiTest.combobox() = onNodeWithTag("combobox")

    private fun ComposeUiTest.search() = onNode(hasSetTextAction())

    private fun ComposeUiTest.openByTouch() {
        combobox().performTouchInput { click() }
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key) {
        search().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.type(text: String) {
        search().performTextInput(text)
        waitForIdle()
    }

    private val isOption = SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionItemInfo)

    /** An option of the open list. The combobox itself shows the text of the chosen one, too. */
    private fun ComposeUiTest.option(text: String) = onNode(hasText(text) and isOption)

    private fun ComposeUiTest.optionCount() = onAllNodes(isOption).fetchSemanticsNodes().size

    private fun ComposeUiTest.assertClosed() = onNode(isPopup()).assertDoesNotExist()

    private fun says(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    // Opening and closing

    @Test
    fun showsThePlaceholderAndThenTheChosenOption() = runComposeUiTest {
        setPage()
        combobox().assert(says("Choose"))
        runOnIdle { value = "Rome" }
        waitForIdle()
        combobox().assert(says("Rome"))
        runOnIdle { value = "Atlantis" }
        waitForIdle()
        combobox().assert(says("Atlantis"))
    }

    @Test
    fun keysATapAndTheMouseOpenItWithTheFocusInTheSearchField() {
        val ways = listOf<ComposeUiTest.() -> Unit>(
            { combobox().performTouchInput { click() } },
            { combobox().performMouseInput { click() } },
            { combobox().focusFromKeyboard(); combobox().performKeyInput { pressKey(Key.Enter) } },
            { combobox().focusFromKeyboard(); combobox().performKeyInput { pressKey(Key.Spacebar) } },
            { combobox().focusFromKeyboard(); combobox().performKeyInput { pressKey(Key.DirectionDown) } },
            { combobox().focusFromKeyboard(); combobox().performKeyInput { withKeyDown(Key.AltLeft) { pressKey(Key.DirectionDown) } } },
        )
        for (open in ways) runComposeUiTest {
            setPage()
            open()
            waitForIdle()
            search().assertIsFocused()
            option("Lima").assertIsDisplayed()
            assertNull(value)
        }
    }

    @Test
    fun aDisabledComboboxDoesNothing() = runComposeUiTest {
        val state = KuiComboboxState(open = true)
        setPage(enabled = false, state = state)
        combobox().assertIsNotEnabled()
        combobox().performMouseInput { click() }
        combobox().performTouchInput { click() }
        waitForIdle()
        assertClosed()
        assertFalse(state.open)
    }

    @Test
    fun backClosesItAndForgetsWhatWasTyped() = runComposeUiTest {
        val state = KuiComboboxState()
        setPage(state = state)
        combobox().focusFromKeyboard()
        combobox().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        type("ro")
        assertEquals("ro", state.query)
        search().waitForSoftKeyboard(true)
        runOnIdle { state.open = true }
        // On a phone, back first closes the keyboard.
        repeat(2) {
            if (state.open) {
                back.press(this)
                if (state.open) search().waitForSoftKeyboard(false)
            }
        }
        assertClosed()
        assertEquals("", state.query)
        assertNull(value)
        combobox().assertIsFocused()
    }

    @Test
    fun codeOpensSearchesAndCloses() = runComposeUiTest {
        val state = KuiComboboxState(open = true)
        state.query = "li"
        setPage(state = state)
        waitForIdle()
        assertEquals(1, optionCount())
        assertNotNull(state.listState)
        runOnIdle { state.query = "" }
        waitForIdle()
        assertEquals(5, optionCount())
        runOnIdle { state.open = false }
        waitForIdle()
        assertClosed()
        assertNull(state.listState)
    }

    // Searching

    @Test
    fun typingFiltersAndEnterChoosesTheFirstMatch() = runComposeUiTest {
        setPage()
        openByTouch()
        type("m")
        option("Rome").assertIsDisplayed()
        option("Lima").assertIsDisplayed()
        option("Paris").assertDoesNotExist()
        type("a")
        option("Rome").assertDoesNotExist()
        press(Key.Enter)
        assertEquals("Lima", value)
        assertClosed()
    }

    @Test
    fun theDoneKeyOfAPhoneChooses() = runComposeUiTest {
        setPage()
        openByTouch()
        type("qui")
        search().performImeAction()
        waitForIdle()
        assertEquals("Quito", value)
        assertClosed()
    }

    @Test
    fun enterRightAfterTypingChoosesAmongTheNewOptions() = runComposeUiTest {
        setPage()
        openByTouch()
        mainClock.autoAdvance = false
        search().performTextInput("quito")
        search().performImeAction()
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals("Quito", value)
    }

    @Test
    fun groupsWithoutAMatchDisappear() = runComposeUiTest {
        setPage()
        openByTouch()
        onNodeWithText("Europe").assertExists()
        type("lima")
        onNodeWithText("Europe").assertDoesNotExist()
        onNodeWithText("America").assertExists()
    }

    @Test
    fun saysThatNothingWasFoundAndEnterThenDoesNothing() = runComposeUiTest {
        setPage()
        openByTouch()
        type("x")
        onNodeWithText("Nothing found").assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        press(Key.Enter)
        press(Key.DirectionDown)
        onNode(isPopup()).assertExists()
        assertNull(value)
        search().performTextClearance()
        waitForIdle()
        option("Paris").assertIsDisplayed()
        press(Key.Enter)
        assertEquals("Paris", value)
    }

    @Test
    fun showsThatOptionsAreLoadingAndThenStartsAtTheFirst() = runComposeUiTest {
        var found by mutableStateOf(emptyList<String>())
        loading = true
        setPage { found.forEach { item(it) } }
        openByTouch()
        type("a")
        onNodeWithText("Please wait").assertIsDisplayed()
        found = listOf("Oslo", "Bern")
        loading = false
        waitForIdle()
        onNodeWithText("Please wait").assertDoesNotExist()
        // Later results replace these, unless the user has moved to one of them.
        found = listOf("Kyiv", "Oslo", "Bern")
        waitForIdle()
        press(Key.DirectionDown)
        found = listOf("Baku", "Kyiv", "Riga", "Oslo", "Bern")
        waitForIdle()
        press(Key.Enter)
        assertEquals("Oslo", value)
    }

    // Moving and choosing

    @Test
    fun theArrowsSkipDisabledOptionsAndStopAtTheEnds() = runComposeUiTest {
        setPage()
        openByTouch()
        press(Key.DirectionDown)
        press(Key.Enter)
        assertEquals("Rome", value, "skips Porto")

        openByTouch()
        repeat(9) { press(Key.DirectionDown) }
        press(Key.DirectionUp)
        press(Key.Enter)
        assertEquals("Lima", value)

        openByTouch()
        press(Key.PageDown)
        press(Key.Enter)
        assertEquals("Quito", value)

        openByTouch()
        press(Key.PageUp)
        press(Key.DirectionUp)
        press(Key.Enter)
        assertEquals("Paris", value)
    }

    @Test
    fun theArrowsLeaveTheFocusInTheSearchFieldAndSayWhereTheUserIs() = runComposeUiTest {
        setPage()
        openByTouch()
        press(Key.DirectionDown)
        search().assertIsFocused()
        option("Rome").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        type("li")
        press(Key.Enter)
        assertEquals("Lima", value)
    }

    @Test
    fun aTapChoosesButNotADisabledOption() = runComposeUiTest {
        setPage()
        openByTouch()
        option("Porto").assertIsNotEnabled()
        option("Porto").performTouchInput { click() }
        waitForIdle()
        assertNull(value)
        option("Lima").performTouchInput { click() }
        waitForIdle()
        assertEquals("Lima", value)
        assertClosed()
    }

    @Test
    fun theMouseMarksAndChooses() = runComposeUiTest {
        setPage()
        combobox().performMouseInput { click() }
        waitForIdle()
        option("Lima").performMouseInput { moveTo(center) }
        waitForIdle()
        search().assertIsFocused()
        press(Key.DirectionDown)
        press(Key.Enter)
        assertEquals("Quito", value, "the keys go on from the mouse")
        combobox().performMouseInput { click() }
        waitForIdle()
        option("Rome").performMouseInput { click() }
        waitForIdle()
        assertEquals("Rome", value)
        assertClosed()
    }

    @Test
    fun startsAtTheChosenOptionUntilSomethingIsTyped() = runComposeUiTest {
        value = "Rome"
        setPage()
        openByTouch()
        option("Rome").assertIsSelected()
        press(Key.DirectionDown)
        press(Key.Enter)
        assertEquals("Lima", value)
        openByTouch()
        type("i")
        press(Key.Enter)
        assertEquals("Paris", value)
    }

    @Test
    fun aChosenOptionThatArrivesLaterIsMarked() = runComposeUiTest {
        var found by mutableStateOf(emptyList<String>())
        value = "Bern"
        setPage { found.forEach { item(it) } }
        openByTouch()
        found = listOf("Oslo", "Bern", "Kyiv")
        waitForIdle()
        press(Key.DirectionDown)
        press(Key.Enter)
        assertEquals("Kyiv", value)
    }

    @Test
    fun severalOptionsAreChosenWithoutClosing() = runComposeUiTest {
        setContent {
            KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                KuiCombobox(
                    values = values,
                    onValuesChange = { values = it },
                    modifier = Modifier.testTag("combobox"),
                    placeholder = "Choose",
                    content = cities,
                )
            }
        }
        combobox().assert(says("Choose"))
        openByTouch()
        option("Rome").assertIsOff().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        option("Rome").performTouchInput { click() }
        waitForIdle()
        option("Rome").assertIsOn()
        press(Key.DirectionDown)
        press(Key.Enter)
        assertEquals(setOf("Rome", "Lima"), values)
        combobox().assert(says("Rome, Lima"))
        press(Key.DirectionUp)
        press(Key.Enter)
        assertEquals(setOf("Lima"), values)
        onNode(isPopup()).assertExists()
    }

    // Long lists, size, and place

    private val numbers: KuiComboboxScope<String>.(String) -> Unit = { query ->
        for (number in 0 until 5000) if (query in "$number") item("$number", "Number $number")
    }

    @Test
    fun aLongListOpensAtTheChosenOptionAndTheKeysReachTheEnds() = runComposeUiTest {
        value = "2500"
        setPage(content = numbers)
        openByTouch()
        option("Number 2500").assertIsDisplayed()
        option("Number 0").assertDoesNotExist()
        press(Key.PageDown)
        option("Number 4999").assertIsDisplayed()
        val below = onNodeWithTag("list").boundsOnScreen().bottom - option("Number 4999").boundsOnScreen().bottom
        assertTrue(abs(below.value - 4f) <= 1.5f, "$below below the last option")
        press(Key.PageUp)
        option("Number 0").assertIsDisplayed()
        repeat(30) { press(Key.DirectionDown) }
        option("Number 30").assertIsDisplayed()
        type("499")
        option("Number 499").assertIsDisplayed()
        press(Key.Enter)
        assertEquals("499", value)
    }

    @Test
    fun theSizeAndPaddingOfTheListCanBeSet() = runComposeUiTest {
        setPage(
            state = KuiComboboxState(open = true),
            listModifier = Modifier.width(320.dp),
            listMaxHeight = 120.dp,
            listPadding = 10.dp,
            content = numbers,
        )
        waitForIdle()
        val list = onNodeWithTag("list").boundsOnScreen()
        val row = option("Number 0").boundsOnScreen()
        val search = search().boundsOnScreen()
        assertTrue(abs((list.right - list.left).value - 320f) <= 1f, "${list.right - list.left} wide")
        assertTrue(abs((row.right - row.left).value - 300f) <= 1f, "the row is ${row.right - row.left} wide")
        assertTrue(abs((list.bottom - search.bottom).value - 121f) <= 1f, "${list.bottom - search.bottom} below the search")
    }

    @Test
    fun theSearchFieldStaysWhereItIsWhileSomeoneTypes() {
        for (at in listOf(Alignment.TopStart, Alignment.BottomStart)) runComposeUiTest {
            setPage(at = at)
            openByTouch()
            search().waitForSoftKeyboard(true)
            val control = combobox().boundsOnScreen()
            val list = onNodeWithTag("list").boundsOnScreen()
            assertEquals(at == Alignment.BottomStart, list.bottom <= control.top)
            // On Android the keyboard opens and moves the page up, so compare beside the control the list belongs to.
            fun besideControl(): DpRect {
                val box = combobox().boundsOnScreen()
                val field = search().boundsOnScreen()
                return DpRect(field.left - box.left, field.top - box.top, field.right - box.left, field.bottom - box.top)
            }
            fun assertBesideControl(expected: DpRect) {
                val actual = besideControl()
                assertEquals(expected.left.value, actual.left.value, 0.01f, "left")
                assertEquals(expected.top.value, actual.top.value, 0.01f, "top")
                assertEquals(expected.right.value, actual.right.value, 0.01f, "right")
                assertEquals(expected.bottom.value, actual.bottom.value, 0.01f, "bottom")
            }
            val before = besideControl()
            type("lima")
            assertBesideControl(before)
            type("x")
            assertBesideControl(before)
        }
    }

    // Screen readers

    @Test
    fun tellsScreenReadersNameValueErrorAndState() = runComposeUiTest {
        value = "Rome"
        setPage(isError = true)
        combobox()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("City")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList))
            .assert(says("Rome"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Choose a city"))
            .performSemanticsAction(SemanticsActions.Expand)
        waitForIdle()
        search().assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Search cities")))
        option("Quito").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals("Quito", value)
        assertClosed()
    }
}
