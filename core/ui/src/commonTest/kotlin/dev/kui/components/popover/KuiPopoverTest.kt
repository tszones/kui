package dev.kui.components.popover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestBack
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.dialog.KuiDialog
import dev.kui.components.dialog.KuiDialogTitle
import dev.kui.components.input.KuiInput
import dev.kui.components.overlay.KuiAlign
import dev.kui.components.overlay.KuiSide
import dev.kui.components.overlay.kuiOpens
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.popupsAreInTheSameWindow
import dev.kui.pressBackKey
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiPopoverTest {

    private val still = KuiMotion(fastMillis = 0, baseMillis = 0)
    private var open by mutableStateOf(false)
    private var requests = 0
    private val back = TestBack()

    @Composable
    private fun Popover(
        modifier: Modifier = Modifier,
        contentModifier: Modifier = Modifier,
        side: KuiSide = KuiSide.Bottom,
        align: KuiAlign = KuiAlign.Center,
        content: @Composable ColumnScope.() -> Unit = {
            KuiButton(onClick = {}, Modifier.testTag("first")) { KuiButtonText("First") }
            KuiButton(onClick = { open = false }, Modifier.testTag("last")) { KuiButtonText("Last") }
        },
    ) {
        val onOpenChange: (Boolean) -> Unit = {
            requests += 1
            open = it
        }
        KuiPopover(open = open, onOpenChange = onOpenChange, modifier = modifier) {
            KuiButton(
                onClick = { open = !open },
                modifier = Modifier.testTag("trigger").kuiOpens(open, onOpenChange),
            ) { KuiButtonText("Open") }
            KuiPopoverContent(contentModifier.testTag("card"), side, align, content = content)
        }
    }

    private fun ComposeUiTest.setPage(
        motion: KuiMotion = still,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable BoxScope.() -> Unit,
    ) = setContent {
        back.Provide {
            KuiTheme(colors = neutralLightColors(), motion = motion) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.fillMaxSize().testTag("page"), content = content)
                }
            }
        }
    }

    private fun ComposeUiTest.show() {
        runOnIdle { open = true }
        waitForIdle()
    }

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.press(key: Key, shift: Boolean = false) {
        onNodeWithTag("card").performKeyInput {
            if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key)
        }
        waitForIdle()
    }

    private fun assertClose(expected: Float, actual: Float, what: String = "") =
        assertTrue(abs(expected - actual) <= 1f, "$what: expected $expected, was $actual")

    // Place

    @Test
    fun opensBelowTheControlInItsMiddle() = runComposeUiTest {
        setPage { Popover(Modifier.align(Alignment.Center)) }
        show()
        val trigger = bounds("trigger")
        val card = bounds("card")
        assertClose(trigger.bottom.value + 4f, card.top.value, "top")
        assertClose((trigger.left + trigger.right).value / 2, (card.left + card.right).value / 2, "middle")
        assertClose(288f, card.width.value, "width")
    }

    @Test
    fun alignsAndPicksTheSideForTheReadingDirection() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            open = false
            setPage(direction = direction) {
                Popover(
                    Modifier.align(Alignment.Center),
                    Modifier.width(100.dp),
                    side = KuiSide.End,
                    align = KuiAlign.Start,
                )
            }
            show()
            val trigger = bounds("trigger")
            val card = bounds("card")
            assertClose(trigger.top.value, card.top.value, "$direction top")
            if (direction == LayoutDirection.Ltr) {
                assertClose(trigger.right.value + 4f, card.left.value, "$direction left")
            } else {
                assertClose(trigger.left.value - 4f, card.right.value, "$direction right")
            }
        }
    }

    @Test
    fun isCompleteInEveryCorner() {
        val corners = listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd)
        for (corner in corners) for (side in listOf(KuiSide.Bottom, KuiSide.End)) runComposeUiTest {
            open = false
            setPage { Popover(Modifier.align(corner), side = side) }
            show()
            val page = bounds("page")
            val card = bounds("card")
            val trigger = bounds("trigger")
            assertTrue(
                card.left >= page.left + 7.dp && card.right <= page.right - 7.dp &&
                    card.top >= page.top + 7.dp && card.bottom <= page.bottom - 7.dp,
                "$corner $side: $card is not inside $page",
            )
            val apart = card.top >= trigger.bottom || card.bottom <= trigger.top ||
                card.left >= trigger.right || card.right <= trigger.left
            assertTrue(apart, "$corner $side: $card covers $trigger")
        }
    }

    @Test
    fun followsTheControlWhenThePageScrolls() = runComposeUiTest {
        lateinit var scroll: ScrollState
        setPage {
            scroll = rememberScrollState()
            Column(Modifier.fillMaxWidth().verticalScroll(scroll)) {
                Box(Modifier.height(200.dp))
                Popover(contentModifier = Modifier.width(150.dp))
                Box(Modifier.height(3000.dp))
            }
        }
        show()
        val before = bounds("card")
        assertClose(bounds("trigger").bottom.value + 4f, before.top.value)
        runOnIdle { scroll.dispatchRawDelta(100f) }
        waitForIdle()
        val after = bounds("card")
        assertTrue(after.top < before.top, "did not move: $after")
        assertClose(bounds("trigger").bottom.value + 4f, after.top.value, "after scrolling")
        // Scrolled out of the window, the card waits at the edge.
        runOnIdle { scroll.dispatchRawDelta(2000f) }
        waitForIdle()
        onNodeWithTag("card").assertIsDisplayed()
        assertTrue(bounds("card").top >= bounds("page").top)
    }

    @Test
    fun scrollsWhenItIsTallerThanTheWindow() = runComposeUiTest {
        setPage {
            Popover(Modifier.align(Alignment.Center)) {
                repeat(40) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
            }
        }
        show()
        val page = bounds("page")
        val card = bounds("card")
        assertTrue(card.top >= page.top && card.bottom <= page.bottom, "$card is not inside $page")
        onNodeWithTag("row39").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aListCanScrollOnItsOwn() = runComposeUiTest {
        setPage {
            KuiPopover(open, { open = it }) {
                KuiButton({ open = true }) { KuiButtonText("Open") }
                KuiPopoverContent(Modifier.testTag("card"), scrollState = null) {
                    LazyColumn { items(1000) { Box(Modifier.size(40.dp).testTag("row$it")) } }
                }
            }
        }
        show()
        onNodeWithTag("row0").assertIsDisplayed()
        assertTrue(bounds("card").bottom <= bounds("page").bottom)
    }

    @Test
    fun staysOnItsSideWhileTheContentGetsShorter() = runComposeUiTest {
        var rows by mutableStateOf(8)
        setPage {
            Popover(Modifier.align(Alignment.BottomCenter)) {
                repeat(rows) { Box(Modifier.size(30.dp)) }
            }
        }
        show()
        val trigger = bounds("trigger")
        assertClose(trigger.top.value - 4f, bounds("card").bottom.value)
        rows = 1
        waitForIdle()
        assertClose(trigger.top.value - 4f, bounds("card").bottom.value, "after it got shorter")
    }

    @Test
    fun openingDoesNotMoveThePage() = runComposeUiTest {
        setPage {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Popover()
                Box(Modifier.size(20.dp).testTag("below"))
            }
        }
        val before = bounds("below")
        show()
        assertEquals(before, bounds("below"))
    }

    @Test
    fun theControlCanFillTheWidth() = runComposeUiTest {
        setPage { Popover(Modifier.width(240.dp), contentModifier = Modifier.width(100.dp)) }
        assertClose(240f, bounds("trigger").width.value)
    }

    // Closing

    @Test
    fun escapeCloses() = runComposeUiTest {
        setPage { Popover() }
        show()
        back.press(this)
        onNodeWithTag("card").assertDoesNotExist()
        assertEquals(1, requests)
    }

    @Test
    fun pressingTheMouseOutsideCloses() = runComposeUiTest {
        setPage { Popover() }
        show()
        onNode(isPopup()).performMouseInput {
            moveTo(bottomRight - Offset(4f, 4f))
            press()
        }
        waitForIdle()
        onNodeWithTag("card").assertDoesNotExist()
        assertEquals(1, requests)
    }

    @Test
    fun clickingTheControlAgainCloses() = runComposeUiTest {
        setPage { Popover() }
        onNodeWithTag("trigger").performClick()
        onNodeWithTag("card").assertIsDisplayed()
        val at = with(density) { bounds("trigger").let { Offset(it.left.toPx() + 9, it.top.toPx() + 9) } }
        onNode(isPopup()).performMouseInput { click(at) }
        onNodeWithTag("card").assertDoesNotExist()
    }

    @Test
    fun aTapOutsideClosesButASwipeDoesNot() = runComposeUiTest {
        setPage { Popover() }
        show()
        onNode(isPopup()).performTouchInput {
            down(center + Offset(0f, 100f))
            moveBy(Offset(0f, 200f))
            up()
        }
        onNodeWithTag("card").assertIsDisplayed()
        onNode(isPopup()).performTouchInput { click(bottomCenter - Offset(0f, 200f)) }
        onNodeWithTag("card").assertDoesNotExist()
    }

    @Test
    fun clicksOnTheCardStayThere() = runComposeUiTest {
        setPage { Popover() }
        show()
        onNodeWithTag("card").performMouseInput { click(Offset(4f, 4f)) }
        onNodeWithTag("card").performTouchInput { click(Offset(4f, 4f)) }
        onNodeWithTag("card").assertIsDisplayed()
        assertEquals(0, requests)
    }

    // Focus

    @Test
    fun focusEntersStaysInsideAndReturns() = runComposeUiTest {
        setPage { Popover() }
        onNodeWithTag("trigger").focusFromKeyboard()
        onNodeWithTag("trigger").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithTag("card").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("first").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("last").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("first").assertIsFocused()
        press(Key.Tab, shift = true)
        onNodeWithTag("last").assertIsFocused()
        back.press(this)
        onNodeWithTag("card").assertDoesNotExist()
        onNodeWithTag("trigger").assertIsFocused()
    }

    @Test
    fun canStartInAField() = runComposeUiTest {
        var text by mutableStateOf("")
        setPage {
            Popover {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                KuiInput(text, { text = it }, Modifier.testTag("field").focusRequester(focus))
            }
        }
        show()
        onNodeWithTag("field").assertIsFocused().performTextInput("Kui")
        waitForIdle()
        assertEquals("Kui", text)
        // On Android the first back closes the keyboard, if one is open.
        back.press(this)
        if (pressBackKey != null && open) back.press(this)
        onNodeWithTag("card").assertDoesNotExist()
    }

    // Together with other layers

    @Test
    fun opensInADialogAndClosesAlone() = runComposeUiTest {
        var dialog by mutableStateOf(true)
        setPage {
            KuiDialog(open = dialog, onDismissRequest = { dialog = false }, Modifier.testTag("dialog")) {
                KuiDialogTitle("Settings")
                Popover(contentModifier = Modifier.width(200.dp))
            }
        }
        waitForIdle()
        onNodeWithTag("trigger").performClick()
        waitForIdle()
        assertClose(bounds("trigger").bottom.value + 4f, bounds("card").top.value)
        back.press(this)
        onNodeWithTag("card").assertDoesNotExist()
        onNodeWithTag("dialog").assertIsDisplayed()
        back.press(this)
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    fun canOpenAnotherOne() = runComposeUiTest {
        var inner by mutableStateOf(false)
        setPage {
            Popover {
                KuiPopover(inner, { inner = it }) {
                    KuiButton({ inner = true }, Modifier.testTag("more")) { KuiButtonText("More") }
                    KuiPopoverContent(Modifier.width(120.dp).testTag("inner"), side = KuiSide.End) {
                        KuiButton({}) { KuiButtonText("Deep") }
                    }
                }
            }
        }
        show()
        onNodeWithTag("more").performClick()
        waitForIdle()
        assertClose(bounds("more").right.value + 4f, bounds("inner").left.value)
        back.press(this)
        onNodeWithTag("inner").assertDoesNotExist()
        onNodeWithTag("card").assertIsDisplayed()
    }

    // Accessibility

    @Test
    fun isADialogNamedByItsTitleAndDescription() = runComposeUiTest {
        setPage {
            Popover {
                KuiPopoverHeader {
                    KuiPopoverTitle("Size")
                    KuiPopoverDescription("Applies to every page.")
                }
            }
        }
        show()
        onNodeWithTag("card")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Size"))
            .assertContentDescriptionEquals("Size\nApplies to every page.")
            .performSemanticsAction(SemanticsActions.Dismiss)
        waitForIdle()
        onNodeWithTag("card").assertDoesNotExist()
    }

    @Test
    fun theControlSaysWhetherItIsOpen() = runComposeUiTest {
        setPage { Popover() }
        onNodeWithTag("trigger")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Collapse))
            .performSemanticsAction(SemanticsActions.Expand)
        waitForIdle()
        onNodeWithTag("card").assertIsDisplayed()
        onNodeWithTag("trigger")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Expand))
            .performSemanticsAction(SemanticsActions.Collapse)
        waitForIdle()
        onNodeWithTag("card").assertDoesNotExist()
    }

    // Look and motion

    @Test
    fun iconsTakeTheColorOfTheCard() = runComposeUiTest {
        val colors = neutralLightColors().copy(cardForeground = Color.Red)
        var inside: Color? = null
        setContent {
            KuiTheme(colors = colors, motion = still) {
                KuiPopover(true, {}) { KuiPopoverContent { inside = LocalKuiContentColor.current } }
            }
        }
        assertEquals(Color.Red, inside)
    }

    @Test
    fun drawsSurfaceBorderAndShadowFromTheTheme() {
        for (colors in listOf(neutralLightColors(), neutralDarkColors())) runComposeUiTest {
            setContent {
                KuiTheme(colors = colors, motion = still) {
                    Box(Modifier.size(320.dp).background(colors.background).testTag("page")) {
                        KuiPopover(true, {}) {
                            Box(Modifier.size(40.dp))
                            KuiPopoverContent(Modifier.width(100.dp).testTag("card"), side = KuiSide.Top) { Box(Modifier.size(20.dp)) }
                        }
                    }
                }
            }
            val rows = onNodeWithTag("card").drawnColors()
            val middle = rows[rows.size / 2]
            assertTrue(middle[0].isCloseTo(colors.border), "border is ${middle[0]}")
            assertTrue(middle[8].isCloseTo(colors.card), "surface is ${middle[8]}")
            if (!popupsAreInTheSameWindow || colors != neutralLightColors()) return@runComposeUiTest
            val card = bounds("card")
            val below = onNodeWithTag("page").drawnColors()[card.bottom.value.toInt() + 2][card.left.value.toInt() + 50]
            assertTrue(below.red in 0.8f..0.99f, "no shadow below: $below")
        }
    }

    @Test
    fun fadesInPlaceWithoutAFlash() = runComposeUiTest {
        // The card is read from a picture of the page.
        if (!popupsAreInTheSameWindow) return@runComposeUiTest
        mainClock.autoAdvance = false
        setContent {
            KuiTheme(colors = neutralDarkColors(), motion = KuiMotion(fastMillis = 200, baseMillis = 200)) {
                Box(Modifier.size(400.dp).background(neutralLightColors().background).testTag("page")) {
                    // In the corner of the window, where the card has to turn over and to move sideways.
                    KuiPopover(open, { open = it }, Modifier.align(Alignment.TopStart)) {
                        Box(Modifier.size(40.dp))
                        KuiPopoverContent(Modifier.width(100.dp).testTag("card")) { Box(Modifier.size(20.dp)) }
                    }
                }
            }
        }
        mainClock.advanceTimeByFrame()

        // A dark card on a white page: 1 is no card. The rows and columns that are not white are where it is.
        class Frame(val red: Float, val dark: List<Pair<Int, Int>>)
        fun frames(count: Int) = List(count) {
            mainClock.advanceTimeByFrame()
            val rows = onNodeWithTag("page").drawnColors()
            val dark = rows.indices.flatMap { y -> rows[y].indices.filter { rows[y][it].red < 0.7f }.map { it to y } }
            Frame(rows.minOf { row -> row.minOf { it.red } }, dark)
        }

        open = true
        val opening = frames(20)
        val reds = opening.map { it.red }
        assertTrue(reds.first() > 0.98f, "first frame: $reds")
        assertTrue(reds.zipWithNext().all { (a, b) -> b <= a + 0.01f }, "not steady: $reds")
        assertTrue(reds.any { it in 0.3f..0.9f } && reds.last() < 0.2f, "$reds")

        val card = bounds("card")
        open = false
        val closing = frames(20)
        val back = closing.map { it.red }
        assertTrue(back.zipWithNext().all { (a, b) -> b >= a - 0.01f }, "not steady: $back")
        assertTrue(back.any { it in 0.3f..0.9f } && back.last() > 0.98f, "$back")
        onNodeWithTag("card").assertDoesNotExist()

        // It travels 8dp towards its place, and is never drawn anywhere else.
        for (frame in opening + closing) for ((x, y) in frame.dark) {
            val inside = x >= card.left.value - 1 && x <= card.right.value + 1 &&
                y >= card.top.value - 9 && y <= card.bottom.value + 1
            assertTrue(inside, "drawn at $x,$y, but the card is at $card")
        }
    }

    @Test
    fun aClosingPopoverTakesNoInput() = runComposeUiTest {
        var clicks = 0
        setPage(motion = KuiMotion(fastMillis = 1000, baseMillis = 0)) {
            Popover { KuiButton({ clicks += 1 }, Modifier.testTag("submit")) { KuiButtonText("Submit") } }
        }
        show()
        mainClock.autoAdvance = false
        open = false
        mainClock.advanceTimeBy(300)
        onNodeWithTag("submit").performMouseInput { click() }
        back.send(this)
        onNode(isPopup()).performMouseInput { click(bottomRight - Offset(4f, 4f)) }
        mainClock.advanceTimeByFrame()
        assertEquals(0, clicks)
        assertEquals(0, requests)
        mainClock.autoAdvance = true
        onNodeWithTag("card").assertDoesNotExist()
    }
}
