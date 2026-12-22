package dev.kui.components.dropdownmenu

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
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
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestBack
import dev.kui.boundsOnScreen
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.menu.KuiMenuCheckboxItem
import dev.kui.components.menu.KuiMenuItem
import dev.kui.components.menu.KuiMenuLabel
import dev.kui.components.menu.KuiMenuRadioItem
import dev.kui.components.menu.KuiMenuSeparator
import dev.kui.components.menu.KuiMenuSub
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.popupsAreInTheSameWindow
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiDropdownMenuTest {

    private val still = KuiMotion(fastMillis = 0, baseMillis = 0)
    private var open by mutableStateOf(false)
    private var chosen = emptyList<String>()
    private val back = TestBack()

    @Composable
    private fun ColumnScope.Items() {
        KuiMenuLabel("File")
        KuiMenuItem("New", { chosen += "New" }, Modifier.testTag("New"), shortcut = "Ctrl+N")
        KuiMenuItem("Open", { chosen += "Open" }, Modifier.testTag("Open"), enabled = false)
        KuiMenuSub("Share", Modifier.testTag("Share")) {
            KuiMenuItem("Email", { chosen += "Email" }, Modifier.testTag("Email"))
            KuiMenuItem("Message", { chosen += "Message" }, Modifier.testTag("Message"))
        }
        KuiMenuItem("Save", { chosen += "Save" }, Modifier.testTag("Save"))
        KuiMenuSeparator()
        KuiMenuItem("Delete", { chosen += "Delete" }, Modifier.testTag("Delete"), destructive = true)
    }

    @Composable
    private fun BoxScope.Menu(
        at: Alignment = Alignment.TopStart,
        enabled: Boolean = true,
        modifier: Modifier = Modifier,
        items: @Composable ColumnScope.() -> Unit = { Items() },
    ) = KuiDropdownMenu(open, { open = it }, Modifier.align(at), enabled) {
        // Closes on a second click, as many people write it.
        KuiButton({ open = !open }, Modifier.testTag("trigger"), enabled = enabled) { KuiButtonText("Actions") }
        KuiDropdownMenuContent(modifier.testTag("menu"), content = items)
    }

    private fun ComposeUiTest.setPage(
        direction: LayoutDirection = LayoutDirection.Ltr,
        sizes: KuiControlSizes = KuiControlSizes.Default,
        content: @Composable BoxScope.() -> Unit = { Menu() },
    ) = setContent {
        back.Provide {
            KuiTheme(colors = KuiThemeDefaults.lightColors, motion = still, controlSizes = sizes) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.fillMaxSize().testTag("page"), content = content)
                }
            }
        }
    }

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag).boundsOnScreen()

    private fun ComposeUiTest.press(keys: List<Key>) {
        for (key in keys) {
            onNode(isPopup()).performKeyInput { pressKey(key) }
            waitForIdle()
        }
    }

    private fun ComposeUiTest.openWithKeyboard(key: Key = Key.Enter) {
        onNodeWithTag("trigger").focusFromKeyboard()
        onNodeWithTag("trigger").performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.openWithCode() {
        runOnIdle { open = true }
        waitForIdle()
    }

    /** The middle of a node, in the layer as large as the window. */
    private fun ComposeUiTest.middle(tag: String): Offset = with(density) {
        val layer = onNode(isPopup()).boundsOnScreen()
        val node = bounds(tag)
        Offset(((node.left + node.right) / 2 - layer.left).toPx(), ((node.top + node.bottom) / 2 - layer.top).toPx())
    }

    private fun ComposeUiTest.mouseTo(at: Offset) {
        onNode(isPopup()).performMouseInput { moveTo(at) }
        waitForIdle()
    }

    private fun assertClose(expected: Float, actual: Float, what: String = "") =
        assertTrue(abs(expected - actual) <= 1f, "$what: expected $expected, was $actual")

    // Keyboard. The same keys as the menu of Radix.

    @Test
    fun enterSpaceAndDownOpenAtTheFirstItem() {
        for (key in listOf(Key.Enter, Key.Spacebar, Key.DirectionDown)) runComposeUiTest {
            open = false
            setPage()
            openWithKeyboard(key)
            onNodeWithTag("New").assertIsFocused()
        }
    }

    @Test
    fun arrowsSkipDisabledItemsAndStopAtTheEnds() = runComposeUiTest {
        setPage()
        openWithKeyboard()
        press(listOf(Key.DirectionUp))
        onNodeWithTag("New").assertIsFocused()
        press(listOf(Key.DirectionDown))
        onNodeWithTag("Share").assertIsFocused()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        onNodeWithTag("Delete").assertIsFocused()
        press(listOf(Key.DirectionDown))
        onNodeWithTag("Delete").assertIsFocused()
        press(listOf(Key.DirectionUp))
        onNodeWithTag("Save").assertIsFocused()
    }

    @Test
    fun homeEndPageUpAndPageDownGoToTheEnds() = runComposeUiTest {
        setPage()
        openWithKeyboard()
        for ((key, tag) in listOf(
            Key.MoveEnd to "Delete", Key.MoveHome to "New", Key.PageDown to "Delete", Key.PageUp to "New",
        )) {
            press(listOf(key))
            onNodeWithTag(tag).assertIsFocused()
        }
    }

    @Test
    fun enterAndSpaceChooseAndFocusReturns() {
        for (key in listOf(Key.Enter, Key.Spacebar)) runComposeUiTest {
            chosen = emptyList()
            open = false
            setPage()
            openWithKeyboard()
            press(listOf(Key.MoveEnd, key))
            assertEquals(listOf("Delete"), chosen)
            onNodeWithTag("menu").assertDoesNotExist()
            onNodeWithTag("trigger").assertIsFocused()
        }
    }

    @Test
    fun aHeldEnterDoesNotOpenTheMenuAgain() = runComposeUiTest {
        setPage()
        openWithKeyboard()
        onNode(isPopup()).performKeyInput {
            keyDown(Key.Enter)
            advanceEventTime(2000)
            keyUp(Key.Enter)
        }
        waitForIdle()
        assertEquals(listOf("New"), chosen)
        onNodeWithTag("menu").assertDoesNotExist()
    }

    @Test
    fun rightOpensASubmenuAndLeftClosesIt() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            open = false
            setPage(direction)
            val (into, out) = if (direction == LayoutDirection.Ltr) {
                Key.DirectionRight to Key.DirectionLeft
            } else {
                Key.DirectionLeft to Key.DirectionRight
            }
            openWithKeyboard()
            press(listOf(Key.DirectionDown, into))
            onNodeWithTag("Email").assertIsFocused()
            press(listOf(Key.DirectionDown))
            onNodeWithTag("Message").assertIsFocused()
            press(listOf(out))
            onNodeWithTag("Message").assertDoesNotExist()
            onNodeWithTag("Share").assertIsFocused()
            // Again, now with Enter.
            press(listOf(Key.Enter))
            onNodeWithTag("Email").assertIsFocused()
        }
    }

    @Test
    fun choosingInASubmenuClosesEverything() = runComposeUiTest {
        setPage()
        openWithKeyboard()
        press(listOf(Key.DirectionDown, Key.DirectionRight, Key.DirectionDown, Key.Enter))
        assertEquals(listOf("Message"), chosen)
        onNodeWithTag("menu").assertDoesNotExist()
        onNodeWithTag("trigger").assertIsFocused()
    }

    @Test
    fun escapeClosesTheMenuAndItsSubmenus() = runComposeUiTest {
        setPage()
        openWithKeyboard()
        press(listOf(Key.DirectionDown, Key.DirectionRight))
        onNodeWithTag("Email").assertIsDisplayed()
        back.press(this)
        onNodeWithTag("menu").assertDoesNotExist()
        onNodeWithTag("Email").assertDoesNotExist()
        onNodeWithTag("trigger").assertIsFocused()
        // The next time it starts from the beginning.
        openWithKeyboard()
        onNodeWithTag("New").assertIsFocused()
        onNodeWithTag("Email").assertDoesNotExist()
    }

    @Test
    fun tabStaysInTheMenu() = runComposeUiTest {
        setPage()
        openWithKeyboard()
        press(listOf(Key.Tab))
        onNodeWithTag("New").assertIsFocused()
    }

    @Test
    fun lettersFindItems() = runComposeUiTest {
        setPage {
            Menu {
                for (name in listOf("Paris", "Porto", "Prague", "Rome", "New York", "New Delhi")) {
                    KuiMenuItem(name, { chosen += name }, Modifier.testTag(name))
                }
            }
        }
        openWithKeyboard()
        press(listOf(Key.R))
        onNodeWithTag("Rome").assertIsFocused()
        mainClock.advanceTimeBy(1500)
    }

    // Mouse and touch

    @Test
    fun aClickOpensAndAClickOnAnItemChooses() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").performMouseInput { click() }
        waitForIdle()
        onNodeWithTag("menu").assertIsDisplayed()
        onNode(isPopup()).performMouseInput { click(middle("Save")) }
        waitForIdle()
        assertEquals(listOf("Save"), chosen)
        onNodeWithTag("menu").assertDoesNotExist()
    }

    @Test
    fun aTapOpensAndATapChooses() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").performTouchInput { click() }
        waitForIdle()
        onNodeWithTag("menu").assertIsDisplayed()
        onNodeWithTag("Save").performTouchInput { click() }
        waitForIdle()
        assertEquals(listOf("Save"), chosen)
        onNodeWithTag("menu").assertDoesNotExist()
    }

    @Test
    fun pressDragAndReleaseChooses() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").performMouseInput {
            moveTo(center)
            press()
        }
        waitForIdle()
        onNodeWithTag("menu").assertIsDisplayed()
        val trigger = middle("trigger")
        val way = middle("Save") - trigger
        onNodeWithTag("trigger").performMouseInput {
            moveBy(way / 2f)
            moveBy(way / 2f)
        }
        waitForIdle()
        onNodeWithTag("Save").assertIsFocused()
        onNodeWithTag("trigger").performMouseInput { release() }
        waitForIdle()
        assertEquals(listOf("Save"), chosen)
        onNodeWithTag("menu").assertDoesNotExist()
    }

    @Test
    fun theKeyboardWorksAfterTheMouseWasLetGo() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").performMouseInput { click() }
        waitForIdle()
        press(listOf(Key.DirectionDown))
        onNodeWithTag("New").assertIsFocused()
        back.press(this)
        onNodeWithTag("menu").assertDoesNotExist()
    }

    @Test
    fun releasingAwayFromTheMenuCloses() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(600f, 2f))
            release()
        }
        waitForIdle()
        assertEquals(emptyList(), chosen)
        onNodeWithTag("menu").assertDoesNotExist()
    }

    @Test
    fun aDisabledButtonOpensNothing() = runComposeUiTest {
        setPage { Menu(enabled = false) }
        onNodeWithTag("trigger").performMouseInput { click() }
        waitForIdle()
        onNodeWithTag("menu").assertDoesNotExist()
    }

    @Test
    fun theMouseMarksItemsAndADisabledOneIsNotChosen() = runComposeUiTest {
        setPage()
        openWithCode()
        mouseTo(middle("New"))
        onNodeWithTag("New").assertIsFocused()
        mouseTo(middle("Open"))
        onNodeWithTag("menu").assertIsFocused()
        onNode(isPopup()).performMouseInput { click(middle("Open")) }
        waitForIdle()
        onNodeWithTag("menu").assertIsDisplayed()
        assertEquals(emptyList(), chosen)
        // The keys go on from where the mouse is.
        mouseTo(middle("Save"))
        press(listOf(Key.DirectionDown))
        onNodeWithTag("Delete").assertIsFocused()
    }

    @Test
    fun restingOnAnItemOpensItsSubmenu() = runComposeUiTest {
        setPage()
        openWithCode()
        mouseTo(middle("Share"))
        mainClock.advanceTimeBy(200)
        waitForIdle()
        onNodeWithTag("Email").assertIsDisplayed()
        onNodeWithTag("Share").assertIsFocused()
        mouseTo(middle("Message"))
        onNodeWithTag("Message").assertIsFocused()
        // Back on another item of the menu.
        mouseTo(middle("New"))
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithTag("Email").assertDoesNotExist()
    }

    @Test
    fun theWayToASubmenuMayCrossOtherItems() = runComposeUiTest {
        setPage { Menu(modifier = Modifier.width(200.dp)) }
        openWithCode()
        val share = middle("Share")
        mouseTo(share)
        mainClock.advanceTimeBy(200)
        waitForIdle()
        val target = middle("Message")
        mainClock.autoAdvance = false
        // Straight to the second row of the submenu. That line passes over "Save".
        val path = (1..8).map { share + (target - share) * (it / 8f) }
        for (at in path) {
            onNode(isPopup()).performMouseInput { moveTo(at) }
            mainClock.advanceTimeByFrame()
        }
        onNodeWithTag("Message").assertIsDisplayed()
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag("Message").assertIsFocused()
    }

    @Test
    fun aTapOpensASubmenu() = runComposeUiTest {
        setPage()
        openWithCode()
        onNodeWithTag("Share").performTouchInput { click() }
        waitForIdle()
        onNodeWithTag("Email").performTouchInput { click() }
        waitForIdle()
        assertEquals(listOf("Email"), chosen)
    }

    @Test
    fun codeOpensAndCloses() = runComposeUiTest {
        open = true
        setPage()
        waitForIdle()
        onNodeWithTag("New").assertIsDisplayed()
        press(listOf(Key.DirectionDown))
        onNodeWithTag("New").assertIsFocused()
        runOnIdle { open = false }
        waitForIdle()
        onNodeWithTag("menu").assertDoesNotExist()
        openWithCode()
        onNodeWithTag("New").assertIsDisplayed()
    }

    @Test
    fun aClickOutsideCloses() = runComposeUiTest {
        setPage()
        openWithCode()
        onNode(isPopup()).performMouseInput { click(bottomRight - Offset(4f, 4f)) }
        waitForIdle()
        onNodeWithTag("menu").assertDoesNotExist()
        assertEquals(emptyList(), chosen)
    }

    // Options

    @Test
    fun checkboxAndRadioItemsReportTheirState() = runComposeUiTest {
        var bar by mutableStateOf(true)
        var place by mutableStateOf("Top")
        setPage {
            Menu {
                KuiMenuCheckboxItem("Bar", bar, { bar = it }, Modifier.testTag("Bar"), closeOnClick = false)
                for (name in listOf("Top", "Bottom")) {
                    KuiMenuRadioItem(name, place == name, { place = name }, Modifier.testTag(name))
                }
            }
        }
        openWithCode()
        onNodeWithTag("Bar").assertIsOn()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        onNodeWithTag("Bar").performTouchInput { click() }
        waitForIdle()
        onNodeWithTag("Bar").assertIsOff()
        onNodeWithTag("Top").assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        onNodeWithTag("Bottom").performTouchInput { click() }
        waitForIdle()
        onNodeWithTag("menu").assertDoesNotExist()
        assertEquals("Bottom", place)
    }

    // Accessibility

    @Test
    fun itemsSayWhatTheyAreAndWhere() = runComposeUiTest {
        setPage()
        openWithCode()
        val menu = onNodeWithTag("menu").fetchSemanticsNode().config[SemanticsProperties.CollectionInfo]
        assertEquals(5, menu.rowCount)
        val places = listOf("New", "Open", "Share", "Save", "Delete").map {
            onNodeWithTag(it).fetchSemanticsNode().config[SemanticsProperties.CollectionItemInfo].rowIndex
        }
        assertEquals(listOf(0, 1, 2, 3, 4), places)
        onNodeWithTag("Open").assertIsNotEnabled()
        onNodeWithText("File").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithTag("Share").performSemanticsAction(SemanticsActions.Expand)
        waitForIdle()
        onNodeWithTag("Email").assertIsDisplayed()
        onNodeWithTag("Share").performSemanticsAction(SemanticsActions.Collapse)
        waitForIdle()
        onNodeWithTag("Email").assertDoesNotExist()
        onNodeWithTag("Save").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(listOf("Save"), chosen)
    }

    // Layout

    @Test
    fun theSubmenuIsLevelWithItsItem() = runComposeUiTest {
        setPage()
        openWithCode()
        onNodeWithTag("Share").performClick()
        waitForIdle()
        assertClose(bounds("Share").top.value, bounds("Email").top.value, "top")
        assertTrue(bounds("Email").left > bounds("menu").right, "covers the menu")
    }

    @Test
    fun submenusTurnAroundAtTheEdge() = runComposeUiTest {
        setPage { Menu(at = Alignment.BottomEnd) }
        openWithCode()
        val page = bounds("page")
        val menu = bounds("menu")
        assertTrue(menu.right <= page.right && menu.bottom <= bounds("trigger").top, "$menu")
        onNodeWithTag("Share").performClick()
        waitForIdle()
        val submenu = bounds("Email")
        assertTrue(submenu.left >= page.left && submenu.right <= page.right, "$submenu is not in $page")
    }

    @Test
    fun aHundredItemsScroll() = runComposeUiTest {
        setPage { Menu { repeat(100) { KuiMenuItem("Item $it", {}, Modifier.testTag("Item $it")) } } }
        openWithKeyboard()
        assertTrue(bounds("menu").bottom <= bounds("page").bottom)
        press(listOf(Key.MoveEnd))
        onNodeWithTag("Item 99").assertIsFocused().assertIsDisplayed()
        press(listOf(Key.MoveHome))
        onNodeWithTag("Item 0").assertIsFocused().assertIsDisplayed()
    }

    @Test
    fun theAppSeesHowFarItIsScrolled() = runComposeUiTest {
        val scroll = ScrollState(0)
        setPage {
            KuiDropdownMenu(open, { open = it }, Modifier.align(Alignment.TopStart)) {
                KuiButton({ open = true }, Modifier.testTag("trigger")) { KuiButtonText("Actions") }
                KuiDropdownMenuContent(scrollState = scroll) {
                    repeat(100) { KuiMenuItem("Item $it", {}, Modifier.testTag("Item $it")) }
                }
            }
        }
        openWithKeyboard()
        press(listOf(Key.MoveEnd))
        assertTrue(scroll.maxValue > 0)
        assertClose(scroll.maxValue.toFloat(), scroll.value.toFloat(), "at the end")
        back.press(this)
        openWithCode()
        assertEquals(0, scroll.value, "starts at the top again")
        onNodeWithTag("Item 0").assertIsDisplayed()
    }

    @Test
    fun theSpaceAroundAndInItemsCanBeSet() = runComposeUiTest {
        setPage {
            KuiDropdownMenu(open, { open = it }, Modifier.align(Alignment.TopStart)) {
                KuiButton({ open = true }, Modifier.testTag("trigger")) { KuiButtonText("Actions") }
                KuiDropdownMenuContent(
                    modifier = Modifier.width(240.dp).testTag("menu"),
                    contentPadding = PaddingValues(start = 12.dp, top = 10.dp, end = 20.dp, bottom = 14.dp),
                    itemPadding = PaddingValues(vertical = 20.dp),
                ) {
                    KuiMenuSub("Share", Modifier.testTag("Share")) {
                        KuiMenuItem("Email", {}, Modifier.testTag("Email"))
                    }
                    KuiMenuSeparator()
                    KuiMenuItem("Delete", {}, Modifier.testTag("Delete"))
                }
            }
        }
        openWithKeyboard()
        val menu = bounds("menu")
        assertClose(12f, (bounds("Share").left - menu.left).value, "start")
        assertClose(10f, (bounds("Share").top - menu.top).value, "top")
        assertClose(20f, (menu.right - bounds("Share").right).value, "end")
        assertClose(14f, (menu.bottom - bounds("Delete").bottom).value, "bottom")
        assertTrue(bounds("Share").height >= 56.dp, "${bounds("Share").height}")
        press(listOf(Key.DirectionRight))
        assertClose(bounds("Share").top.value, bounds("Email").top.value, "the submenu is level with its item")
        assertClose(bounds("Share").height.value, bounds("Email").height.value, "and has the same items")
    }

    @Test
    fun itemsAreLargerForTouch() = runComposeUiTest {
        setPage(sizes = KuiControlSizes.Touch)
        openWithCode()
        assertClose(44f, bounds("New").height.value)
    }

    @Test
    fun longTextWrapsAndTheWidthCanBeSet() = runComposeUiTest {
        var width by mutableStateOf<Modifier>(Modifier)
        setPage {
            Menu(modifier = width) {
                KuiMenuItem("Keep every file of this project on every computer of the team", {}, Modifier.testTag("long"))
            }
        }
        openWithCode()
        assertTrue(bounds("menu").width <= 320.5.dp, "${bounds("menu").width}")
        assertTrue(bounds("long").height > 40.dp, "one line")
        runOnIdle { width = Modifier.width(240.dp) }
        waitForIdle()
        assertClose(240f, bounds("menu").width.value)
        assertClose(232f, bounds("long").width.value, "the item fills the menu")
    }

    // Look

    @Test
    fun onlyTheKeyboardDrawsAFocusRing() = runComposeUiTest {
        val colors = KuiThemeDefaults.lightColors
        setPage()
        openWithKeyboard()
        fun edge(tag: String) = onNodeWithTag(tag).drawnColors().let { it[it.size / 2][0] }
        fun fill(tag: String) = onNodeWithTag(tag).drawnColors().let { it[it.size / 2][4] }
        assertTrue(edge("New").isCloseTo(colors.ring), "${edge("New")}")
        assertTrue(fill("New").isCloseTo(colors.accent), "${fill("New")}")
        if (!popupsAreInTheSameWindow) return@runComposeUiTest
        mouseTo(middle("Save"))
        assertTrue(edge("Save").isCloseTo(colors.accent), "${edge("Save")}")
        assertTrue(edge("New").isCloseTo(colors.card), "${edge("New")}")
    }
}
