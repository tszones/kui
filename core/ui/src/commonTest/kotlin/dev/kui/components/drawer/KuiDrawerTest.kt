package dev.kui.components.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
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
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.TestBack
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiDrawerTest {

    private val back = TestBack()
    private var open by mutableStateOf(false)
    private var requests = 0
    private lateinit var state: KuiDrawerState

    private fun ComposeUiTest.setPage(
        vararg heights: Float,
        motion: KuiMotion = KuiMotion.Default,
        dismissOnDrag: Boolean = true,
        closes: Boolean = true,
        content: @Composable () -> Unit = {
            KuiDrawerContent { Box(Modifier.fillMaxWidth().height(200.dp).testTag("body")) }
        },
    ) = setContent {
        back.Provide {
            KuiTheme(colors = KuiThemeDefaults.lightColors, motion = motion) {
                Box(Modifier.fillMaxSize().background(KuiThemeDefaults.lightColors.background)) {
                    KuiButton({ open = true }, Modifier.testTag("trigger")) { KuiButtonText("Open") }
                    state = rememberKuiDrawerState(*heights)
                    KuiDrawer(
                        open = open,
                        onDismissRequest = {
                            requests += 1
                            if (closes) open = false
                        },
                        modifier = Modifier.testTag("drawer"),
                        state = state,
                        dismissOnDrag = dismissOnDrag,
                    ) {
                        KuiDrawerHeader(Modifier.testTag("header")) {
                            KuiDrawerTitle("Share")
                            KuiDrawerDescription("Anyone with the link can view it.")
                        }
                        content()
                        KuiDrawerFooter(Modifier.testTag("footer")) {
                            KuiButton({ open = false }, Modifier.testTag("done")) { KuiButtonText("Done") }
                        }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.show() {
        runOnIdle { open = true }
        waitForIdle()
    }

    private fun ComposeUiTest.drawerIsThere(): Boolean = onAllNodes(hasTestTag("drawer")).fetchSemanticsNodes().isNotEmpty()

    /** Height of the part above the bottom of the window. */
    private fun ComposeUiTest.shown(): Float {
        val window = onNode(isPopup()).getUnclippedBoundsInRoot()
        return (window.bottom - onNodeWithTag("drawer").getUnclippedBoundsInRoot().top).value
    }

    private fun ComposeUiTest.window(): Float =
        onNode(isPopup()).getUnclippedBoundsInRoot().let { (it.bottom - it.top).value }

    /** Drags [tag] down by [dp] slowly, stops, and lets go. */
    private fun ComposeUiTest.pull(tag: String, dp: Float) {
        onNodeWithTag(tag).performTouchInput {
            val steps = 20
            down(Offset(center.x, 10f * density))
            repeat(steps) { moveBy(Offset(0f, dp * density / steps), delayMillis = 16) }
            repeat(10) { moveBy(Offset.Zero, delayMillis = 16) }
            up()
        }
        waitForIdle()
    }

    /** A short, fast movement. */
    private fun ComposeUiTest.flick(tag: String, dp: Float) {
        onNodeWithTag(tag).performTouchInput {
            down(Offset(center.x, 10f * density))
            repeat(5) { moveBy(Offset(0f, dp * density / 5), delayMillis = 8) }
            up()
        }
        waitForIdle()
    }

    private fun assertClose(expected: Float, actual: Float) =
        assertTrue(abs(expected - actual) <= 2f, "$actual, not $expected")

    // Dragging

    @Test
    fun followsTheFinger() = runComposeUiTest {
        setPage()
        show()
        val rest = shown()
        onNodeWithTag("header").performTouchInput {
            down(center)
            // The first movement only starts the drag.
            moveBy(Offset(0f, 30f * density))
        }
        val before = shown()
        onNodeWithTag("header").performTouchInput { moveBy(Offset(0f, 40f * density)) }
        assertClose(before - 40f, shown())
        onNodeWithTag("header").performTouchInput { moveBy(Offset(0f, -40f * density)) }
        assertClose(before, shown())
        onNodeWithTag("header").performTouchInput {
            repeat(10) { moveBy(Offset.Zero, delayMillis = 16) }
            up()
        }
        waitForIdle()
        assertClose(rest, shown())
        assertEquals(0, requests)
    }

    @Test
    fun aLongPullClosesAndAShortOneDoesNot() = runComposeUiTest {
        setPage()
        show()
        val rest = shown()
        pull("header", rest * 0.3f)
        assertClose(rest, shown())
        assertEquals(0, requests)
        pull("header", rest * 0.8f)
        onNodeWithTag("drawer").assertDoesNotExist()
        assertEquals(1, requests)
    }

    @Test
    fun aFlickClosesFromAnywhere() = runComposeUiTest {
        setPage(0.9f)
        show()
        flick("header", 60f)
        onNodeWithTag("drawer").assertDoesNotExist()
        assertEquals(1, requests)
    }

    @Test
    fun opensAgainAfterADrag() = runComposeUiTest {
        setPage()
        show()
        val rest = shown()
        flick("header", 60f)
        onNodeWithTag("drawer").assertDoesNotExist()
        show()
        assertClose(rest, shown())
    }

    @Test
    fun returnsWhenTheCallerKeepsItOpen() = runComposeUiTest {
        setPage(closes = false)
        show()
        val rest = shown()
        pull("header", rest * 0.8f)
        assertEquals(1, requests)
        assertClose(rest, shown())
    }

    @Test
    fun givesWayOnlyALittleWhenItCannotBeDraggedAway() = runComposeUiTest {
        setPage(dismissOnDrag = false)
        show()
        val rest = shown()
        onNodeWithTag("header").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 20f * density)) }
        }
        assertTrue(shown() in rest - 121f..rest - 10f, "${shown()} of $rest")
        onNodeWithTag("header").performTouchInput { up() }
        waitForIdle()
        assertClose(rest, shown())
        flick("header", 100f)
        assertClose(rest, shown())
        assertEquals(0, requests)
    }

    @Test
    fun aMouseCanDragIt() = runComposeUiTest {
        setPage()
        show()
        val rest = shown()
        onNodeWithTag("header").performMouseInput {
            moveTo(center)
            press()
            repeat(20) { moveBy(Offset(0f, rest * 0.8f * density / 20)) }
            repeat(10) { moveBy(Offset.Zero, delayMillis = 16) }
            release()
        }
        waitForIdle()
        onNodeWithTag("drawer").assertDoesNotExist()
        assertEquals(1, requests)
    }

    // Heights

    @Test
    fun stopsAtItsHeights() = runComposeUiTest {
        setPage(0.8f, 0.4f)
        show()
        assertClose(window() * 0.4f, shown())
        assertEquals(0.4f, state.height)
        flick("header", -60f)
        assertClose(window() * 0.8f, shown())
        assertEquals(0.8f, state.height)
        pull("header", window() * 0.3f)
        assertClose(window() * 0.4f, shown())
        runOnIdle { state.moveTo(0.8f) }
        waitForIdle()
        assertClose(window() * 0.8f, shown())
        assertEquals(0, requests)
    }

    @Test
    fun theFooterIsVisibleAtEveryHeight() = runComposeUiTest {
        setPage(0.4f, 0.8f)
        show()
        repeat(2) {
            val window = onNode(isPopup()).getUnclippedBoundsInRoot()
            val below = (window.bottom - onNodeWithTag("footer").getUnclippedBoundsInRoot().bottom).value
            assertTrue(below in 23f..100f, "$below below the footer")
            runOnIdle { state.moveTo(0.8f) }
            waitForIdle()
        }
    }

    @Test
    fun growsAndShrinksWithItsContentWithoutAJump() = runComposeUiTest {
        var rows by mutableStateOf(2)
        setPage() {
            KuiDrawerContent {
                repeat(rows) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
            }
        }
        show()
        for (count in listOf(5, 1)) {
            val before = shown()
            mainClock.autoAdvance = false
            rows = count
            val steps = List(40) { shown().also { mainClock.advanceTimeByFrame() } }
            mainClock.autoAdvance = true
            waitForIdle()
            val after = shown()
            assertTrue(abs(after - before) > 100f, "from $before to $after")
            val whole = steps + after
            assertTrue(whole.zipWithNext().all { (a, b) -> abs(b - a) < abs(after - before) / 2 }, "a jump: $whole")
            assertTrue(whole.all { it in minOf(before, after) - 1f..maxOf(before, after) + 1f }, "too far: $whole")
            // Nothing is left empty: the actions are as close to the bottom as before.
            val window = onNode(isPopup()).getUnclippedBoundsInRoot()
            val below = (window.bottom - onNodeWithTag("footer").getUnclippedBoundsInRoot().bottom).value
            assertTrue(below in 23f..100f, "$below below the footer")
        }
    }

    @Test
    fun theFooterIsVisibleInALowWindow() = runComposeUiTest {
        // As parts of the window these are far too low for a title, a list, and a button.
        setPage(0.05f, 0.1f, content = list)
        show()
        val footer = onNodeWithTag("footer").getUnclippedBoundsInRoot()
        val rows = onNodeWithTag("list").getUnclippedBoundsInRoot()
        val window = onNode(isPopup()).getUnclippedBoundsInRoot()
        assertTrue(footer.bottom <= window.bottom - 23.dp, "$footer in $window")
        assertTrue(rows.bottom <= footer.top && rows.bottom - rows.top >= 60.dp, "$rows above $footer")
    }

    @Test
    fun theHandleIsAButtonForTheHeights() = runComposeUiTest {
        setPage(0.4f, 0.8f)
        show()
        val handle = onNodeWithContentDescription("Resize")
        handle.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "40%"))
        handle.performClick()
        waitForIdle()
        assertClose(window() * 0.8f, shown())
        handle.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "80%"))
        handle.focusFromKeyboard()
        handle.performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertClose(window() * 0.4f, shown())
        // It does not close the drawer from the lowest height.
        handle.performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()
        assertClose(window() * 0.4f, shown())
        handle.performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        assertClose(window() * 0.8f, shown())
    }

    @Test
    fun aHandleWithoutHeightsIsOnlyDecoration() = runComposeUiTest {
        setPage()
        show()
        onNodeWithContentDescription("Resize").assertDoesNotExist()
    }

    // Lists

    private val list: @Composable () -> Unit = {
        KuiDrawerContent(scrollable = false) {
            LazyColumn(Modifier.testTag("list")) {
                items(200) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
            }
        }
    }

    @Test
    fun aListScrollsBeforeTheDrawerMoves() = runComposeUiTest {
        setPage(0.6f, content = list)
        show()
        val rest = shown()
        onNodeWithTag("list").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -30f * density), delayMillis = 16) }
            repeat(10) { moveBy(Offset.Zero, delayMillis = 16) }
            up()
        }
        waitForIdle()
        onNodeWithTag("row0").assertDoesNotExist()
        assertClose(rest, shown())
        // Down again: first the 300dp the list was scrolled by, then the drawer.
        onNodeWithTag("list").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 20f * density), delayMillis = 16) }
        }
        assertClose(rest, shown())
        onNodeWithTag("list").performTouchInput { repeat(10) { moveBy(Offset(0f, 20f * density), delayMillis = 16) } }
        onNodeWithTag("row0").assertIsDisplayed()
        assertTrue(shown() < rest - 40f, "${shown()} of $rest")
        // Back up: the drawer returns before the list scrolls.
        onNodeWithTag("list").performTouchInput { repeat(4) { moveBy(Offset(0f, -40f * density), delayMillis = 16) } }
        assertClose(rest, shown())
        onNodeWithTag("list").performTouchInput {
            repeat(10) { moveBy(Offset.Zero, delayMillis = 16) }
            up()
        }
        waitForIdle()
        assertClose(rest, shown())
        assertEquals(0, requests)
    }

    @Test
    fun pullingAListAtItsStartClosesTheDrawer() = runComposeUiTest {
        setPage(0.6f, content = list)
        show()
        flick("list", 120f)
        onNodeWithTag("drawer").assertDoesNotExist()
        assertEquals(1, requests)
    }

    @Test
    fun aListThatFlingsToItsStartDoesNotCloseTheDrawer() = runComposeUiTest {
        setPage(0.6f, content = list)
        show()
        val rest = shown()
        flick("list", -150f)
        flick("list", 150f)
        flick("list", 60f)
        // The list may take the first flicks; what counts is that a list still on its way does not pull.
        if (drawerIsThere()) assertClose(rest, shown())
    }

    @Test
    fun aListLiftsALowDrawerFirst() = runComposeUiTest {
        setPage(0.4f, 0.8f, content = list)
        show()
        onNodeWithTag("list").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -20f * density), delayMillis = 16) }
        }
        onNodeWithTag("row0").assertIsDisplayed()
        assertTrue(shown() > window() * 0.4f + 100f, "${shown()}")
        onNodeWithTag("list").performTouchInput { up() }
        waitForIdle()
        assertClose(window() * 0.8f, shown())
    }

    @Test
    fun aVeryShortFlickLiftsTheDrawerAndNotTheList() = runComposeUiTest {
        setPage(0.4f, 0.8f, content = list)
        show()
        onNodeWithTag("list").performTouchInput {
            down(center)
            // So fast that the finger is gone before the list has reported all of it.
            repeat(3) { moveBy(Offset(0f, -40f * density), delayMillis = 0) }
            up()
        }
        waitForIdle()
        val first = onNodeWithTag("row0").getUnclippedBoundsInRoot().top - onNodeWithTag("list").getUnclippedBoundsInRoot().top
        assertClose(0f, first.value)
        assertTrue(shown() > window() * 0.4f - 1f, "${shown()}")
    }

    @Test
    fun aMouseWheelScrollsTheListOnly() = runComposeUiTest {
        setPage(0.4f, 0.8f, content = list)
        show()
        val rest = shown()
        onNodeWithTag("list").performMouseInput {
            moveTo(center)
            repeat(5) { scroll(-3f) }
        }
        waitForIdle()
        assertClose(rest, shown())
        onNodeWithTag("list").performMouseInput { repeat(5) { scroll(3f) } }
        waitForIdle()
        assertClose(rest, shown())
        assertEquals(0, requests)
    }

    // Closing, focus, and semantics, which it shares with the dialog

    @Test
    fun escapeAClickOutsideAndTheDismissActionClose() = runComposeUiTest {
        setPage()
        show()
        back.press(this)
        onNodeWithTag("drawer").assertDoesNotExist()
        show()
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        waitForIdle()
        onNodeWithTag("drawer").assertDoesNotExist()
        show()
        onNodeWithTag("drawer").performSemanticsAction(SemanticsActions.Dismiss)
        waitForIdle()
        onNodeWithTag("drawer").assertDoesNotExist()
        assertEquals(3, requests)
    }

    @Test
    fun focusEntersStaysInsideAndReturns() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").focusFromKeyboard()
        onNodeWithTag("trigger").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithTag("drawer").assertIsFocused().assertContentDescriptionEquals("Share\nAnyone with the link can view it.")
        onNode(isPopup()).performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        onNodeWithTag("done").assertIsFocused()
        onNode(isPopup()).performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
        onNodeWithTag("done").assertIsFocused()
        back.press(this)
        onNodeWithTag("trigger").assertIsFocused()
    }

    // Motion

    @Test
    fun slidesInAndOutWithoutAJump() {
        for (heights in listOf(floatArrayOf(), floatArrayOf(0.4f, 0.8f))) for (drag in listOf(true, false)) runComposeUiTest {
            open = false
            mainClock.autoAdvance = false
            setPage(*heights, dismissOnDrag = drag)
            mainClock.advanceTimeByFrame()
            open = true
            mainClock.advanceTimeByFrame()
            val opening = List(40) { shown().also { mainClock.advanceTimeByFrame() } }
            assertClose(0f, opening.first())
            assertTrue(opening.zipWithNext().all { (a, b) -> b >= a - 0.5f }, "not steady: $opening")
            assertTrue(opening.any { it in opening.last() * 0.1f..opening.last() * 0.9f }, "$opening")

            open = false
            val closing = buildList {
                repeat(40) {
                    if (drawerIsThere()) add(shown())
                    mainClock.advanceTimeByFrame()
                }
            }
            assertClose(opening.last(), closing.first())
            assertTrue(closing.zipWithNext().all { (a, b) -> b <= a + 0.5f }, "not steady: $closing")
            assertTrue(closing.last() < opening.last() * 0.1f, "$closing")
            onNodeWithTag("drawer").assertDoesNotExist()
        }
    }

    @Test
    fun changesItsMindWithoutAJump() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage()
        mainClock.advanceTimeByFrame()
        open = true
        repeat(10) { mainClock.advanceTimeByFrame() }
        val seen = mutableListOf<Float>()
        repeat(6) { round ->
            open = round % 2 == 1
            repeat(5) {
                seen += shown()
                mainClock.advanceTimeByFrame()
            }
        }
        val steps = seen.zipWithNext { a, b -> abs(a - b) }
        assertTrue(steps.max() < seen.max() * 0.35f, "jumps: $seen")
        open = true
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag("drawer").assertIsDisplayed()
    }

    @Test
    fun aFingerCatchesAMovingDrawer() = runComposeUiTest {
        setPage(0.6f)
        mainClock.autoAdvance = false
        open = true
        repeat(10) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("header").performTouchInput { down(center) }
        mainClock.advanceTimeByFrame()
        val caught = shown()
        assertTrue(caught < window() * 0.6f - 5f, "it had already arrived: $caught")
        repeat(10) { mainClock.advanceTimeByFrame() }
        assertClose(caught, shown())
        onNodeWithTag("header").performTouchInput { up() }
        mainClock.autoAdvance = true
        waitForIdle()
        assertClose(window() * 0.6f, shown())
    }

    @Test
    fun aSecondFlickOnTheListScrollsItWhileTheDrawerStillMoves() {
        // The later the second one comes, the closer the drawer is to its place.
        for (frames in 1..6) runComposeUiTest {
            open = false
            setPage(0.4f, 0.8f, content = list)
            show()
            mainClock.autoAdvance = false
            fun flickUp() = onNodeWithTag("list").performTouchInput {
                down(center)
                repeat(5) { moveBy(Offset(0f, -30f * density), delayMillis = 8) }
                up()
            }
            flickUp()
            repeat(frames) { mainClock.advanceTimeByFrame() }
            onNodeWithTag("row0").assertIsDisplayed()
            repeat(2) {
                flickUp()
                repeat(8) {
                    mainClock.advanceTimeByFrame()
                    assertTrue(shown() <= window() * 0.8f + 1f, "past its height after $frames frames: ${shown()} of ${window() * 0.8f}")
                }
            }
            mainClock.autoAdvance = true
            waitForIdle()
            onNodeWithTag("row0").assertDoesNotExist()
            assertClose(window() * 0.8f, shown())
            assertEquals(0, requests)
        }
    }

    @Test
    fun catchingAMovingDrawerDoesNotClickWhatIsUnderTheFinger() = runComposeUiTest {
        var clicks = 0
        setPage(0.4f, 0.8f) {
            KuiDrawerContent { Box(Modifier.fillMaxWidth().height(400.dp).testTag("body").clickable { clicks += 1 }) }
        }
        show()
        mainClock.autoAdvance = false
        runOnUiThread { state.moveTo(0.8f) }
        repeat(4) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("body").performTouchInput { click(Offset(center.x, 10f * density)) }
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(0, clicks)
        onNodeWithTag("body").performTouchInput { click(Offset(center.x, 10f * density)) }
        waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun zeroMotionOpensAndClosesAtOnce() = runComposeUiTest {
        setPage(motion = KuiMotion(0, 0))
        mainClock.autoAdvance = false
        open = true
        repeat(4) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("done").assertIsDisplayed()
        open = false
        repeat(4) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("drawer").assertDoesNotExist()
    }
}
