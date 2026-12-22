package dev.kui.components.scrollarea

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

@OptIn(ExperimentalTestApi::class, ExperimentalFoundationApi::class)
class KuiScrollAreaTest {
    private val still = KuiMotion(fastMillis = 0, baseMillis = 0)
    private val colors = KuiThemeDefaults.lightColors
    private lateinit var scope: CoroutineScope

    /** An area of 200dp by 200dp. One dp is two pixels, so that a mistake between the two shows. */
    private fun ComposeUiTest.area(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        setContent {
            scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalDensity provides Density(2f), LocalLayoutDirection provides direction) {
                KuiTheme(appearance = KuiAppearance.Light, motion = still) {
                    Box(Modifier.testTag("area").size(200.dp).background(colors.background), propagateMinConstraints = true) {
                        content()
                    }
                }
            }
        }
        // Whatever the system, start as someone with a mouse.
        onNodeWithTag("area").performMouseInput { moveTo(center) }
        waitForIdle()
    }

    private fun ComposeUiTest.scroll(state: ScrollableState, by: Float) {
        runOnIdle { scope.launch(start = CoroutineStart.UNDISPATCHED) { state.scrollBy(by) } }
        waitForIdle()
    }

    /**
     * Scrolls [by] pixels at a time until [state] can go no further, and calls [check] after each step.
     * The layout is up to date at once. Hundreds of steps with a frame for each take minutes on an Android emulator.
     */
    private fun ComposeUiTest.scrollToEnd(state: ScrollableState, by: Float, check: () -> Unit) = runOnIdle {
        while (if (by > 0) state.canScrollForward else state.canScrollBackward) {
            state.dispatchRawDelta(by)
            check()
        }
    }

    /** The dp from the start to the end of the thumb, [inset] dp into the area. */
    private fun ComposeUiTest.thumb(vertical: Boolean = true, inset: Int = 196): IntRange? {
        val pixels = onNodeWithTag("area").drawnColors()
        val line = if (vertical) pixels.map { it[inset] } else pixels[inset]
        val drawn = line.indices.filter { !line[it].isCloseTo(colors.background) }
        return if (drawn.isEmpty()) null else drawn.first()..drawn.last()
    }

    private val IntRange.length get() = last - first + 1

    private fun near(expected: Number, actual: Number, tolerance: Number = 1, message: String = "") =
        assertTrue(abs(expected.toDouble() - actual.toDouble()) <= tolerance.toDouble(), "$message expected $expected, was $actual")

    @Test
    fun thumbShowsHowMuchIsVisibleAndWhere() = runComposeUiTest {
        val state = ScrollState(0)
        area { KuiScrollArea(state = state) { Box(Modifier.size(100.dp, 800.dp)) } }
        // A quarter is visible, on a track of 196dp.
        val start = assertNotNull(thumb())
        near(2, start.first)
        near(49, start.length)
        scroll(state, state.maxValue / 2f)
        near(2 + 147 / 2, thumb()!!.first)
        scroll(state, 10_000f)
        near(197, thumb()!!.last)
    }

    @Test
    fun nothingIsInTheWayWhenEverythingFits() = runComposeUiTest {
        var clicks = 0
        area { KuiScrollArea { Box(Modifier.fillMaxWidth().height(200.dp).clickable(null, null) { clicks++ }) } }
        assertNull(thumb())
        onNodeWithTag("area").performMouseInput { moveTo(centerRight.copy(x = 392f)); press(); release() }
        assertEquals(1, clicks)
    }

    @Test
    fun thumbNeverGetsTooSmallToGrab() = runComposeUiTest {
        area { KuiScrollArea { Box(Modifier.size(100.dp, 200_00.dp)) } }
        near(32, thumb()!!.length)
    }

    @Test
    fun draggingTheThumbMovesTheContent() = runComposeUiTest {
        val state = ScrollState(0)
        area { KuiScrollArea(state = state) { Box(Modifier.size(100.dp, 800.dp)) } }
        onNodeWithTag("area").performMouseInput {
            // 10dp into the thumb. It must not jump to have its middle under the pointer.
            moveTo(Offset(392f, 24f))
            press()
            moveBy(Offset(-200f, 147f))
        }
        waitForIdle()
        near(state.maxValue / 2, state.value, 4)
        near(12 - 10 + 73, thumb()!!.first)
        // Past the end and back: the thumb waits until the pointer is over it again.
        onNodeWithTag("area").performMouseInput { moveBy(Offset(0f, 1000f)) }
        waitForIdle()
        assertEquals(state.maxValue, state.value)
        onNodeWithTag("area").performMouseInput { moveBy(Offset(0f, -1000f)); release() }
        waitForIdle()
        near(state.maxValue / 2, state.value, 4)
    }

    @Test
    fun clickOnTheTrackScrollsByAPage() = runComposeUiTest {
        val state = ScrollState(0)
        area { KuiScrollArea(state = state) { Box(Modifier.size(100.dp, 2000.dp)) } }
        fun click(y: Float) {
            onNodeWithTag("area").performMouseInput { moveTo(Offset(392f, y)); press(); release() }
            mainClock.advanceTimeBy(1000)
            waitForIdle()
        }
        click(390f)
        assertEquals(360, state.value)
        click(390f)
        assertEquals(720, state.value)
        click(4f)
        assertEquals(360, state.value)
    }

    @Test
    fun holdingTheTrackGoesOnUntilTheThumbIsUnderThePointer() = runComposeUiTest {
        val state = ScrollState(0)
        area { KuiScrollArea(state = state) { Box(Modifier.size(100.dp, 2000.dp)) } }
        onNodeWithTag("area").performMouseInput { moveTo(Offset(392f, 200f)); press() }
        mainClock.advanceTimeBy(5000)
        waitForIdle()
        val thumb = thumb()!!
        assertTrue(100 in thumb, "$thumb")
        onNodeWithTag("area").performMouseInput { release() }
        val rest = state.value
        mainClock.advanceTimeBy(1000)
        assertEquals(rest, state.value)
    }

    @Test
    fun otherMouseButtonsDoNotScroll() = runComposeUiTest {
        val state = ScrollState(0)
        area { KuiScrollArea(state = state) { Box(Modifier.size(100.dp, 2000.dp)) } }
        onNodeWithTag("area").performMouseInput {
            moveTo(Offset(392f, 300f))
            press(MouseButton.Secondary)
            release(MouseButton.Secondary)
        }
        mainClock.advanceTimeBy(1000)
        assertEquals(0, state.value)
    }

    @Test
    fun getsThickerUnderThePointer() = runComposeUiTest {
        area { KuiScrollArea { Box(Modifier.size(100.dp, 800.dp)) } }
        fun width() = onNodeWithTag("area").drawnColors()[20].count { !it.isCloseTo(colors.background) }
        assertEquals(4, width())
        onNodeWithTag("area").performMouseInput { moveTo(centerRight.copy(x = 392f)) }
        waitForIdle()
        assertEquals(8, width())
        onNodeWithTag("area").performMouseInput { moveTo(center) }
        waitForIdle()
        assertEquals(4, width())
    }

    /** Rows between 20dp and 260dp, the tall ones together, which is the worst case for a guess. */
    private fun height(index: Int): Dp = if (index in 20..34) (150 + index * 53 % 110).dp else (20 + index * 37 % 30).dp

    @Composable
    private fun UnevenList(state: LazyListState, count: Int = 60) {
        KuiScrollArea(vertical = state) {
            LazyColumn(state = state, contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(count) { Box(Modifier.fillMaxWidth().height(height(it))) }
            }
        }
    }

    @Test
    fun thumbDoesNotJumpInAListOfUnevenRows() = runComposeUiTest {
        val state = LazyListState()
        area { UnevenList(state) }
        val bar = KuiScrollbarState(state, Orientation.Vertical)
        val size = IntSize(24, 400)
        val density = Density(2f)
        var last = runOnIdle { bar.thumb(size, density) }
        assertEquals(4f, last.start)
        val forward = mutableListOf(0f)
        scrollToEnd(state, 10f) {
            val now = bar.thumb(size, density)
            assertTrue(now.start >= last.start, "went back from ${last.start} to ${now.start}")
            assertTrue(now.start - last.start < 6f, "jumped from ${last.start} to ${now.start}")
            assertTrue(abs(now.length - last.length) < 3f, "length went from ${last.length} to ${now.length}")
            forward += bar.content.fraction
            last = now
        }
        near(396f, last.start + last.length)
        // The way back passes the same places.
        val back = forward.asReversed().iterator()
        back.next()
        scrollToEnd(state, -10f) { near(back.next(), bar.content.fraction, 0.02f) }
    }

    @Test
    fun thumbStaysUnderThePointerInAListOfUnevenRows() = runComposeUiTest {
        val state = LazyListState()
        area { UnevenList(state) }
        fun place() = runOnIdle { state.firstVisibleItemIndex * 10_000 + state.firstVisibleItemScrollOffset }
        onNodeWithTag("area").performMouseInput { moveTo(Offset(392f, 14f)); press() }
        waitForIdle()
        val grabbed = thumb()!!
        var previous = place()
        var moved = 0
        while (runOnIdle { state.canScrollForward }) {
            onNodeWithTag("area").performMouseInput { moveBy(Offset(0f, 2f)) }
            waitForIdle()
            moved++
            assertTrue(moved < 200, "never reached the end")
            assertTrue(place() >= previous, "the content went back")
            previous = place()
            if (moved % 10 == 0) {
                near(grabbed.first + moved, thumb()!!.first)
                assertEquals(grabbed.length, thumb()!!.length)
                // The content is where the thumb says it is.
                val shown = (thumb()!!.first - 2f) / (196 - grabbed.length)
                near(shown, runOnIdle { kuiScrollPosition(state).fraction }, 0.02f)
            }
        }
        val before = thumb()!!
        onNodeWithTag("area").performMouseInput { release() }
        waitForIdle()
        near(before.last, thumb()!!.last)
    }

    @Test
    fun letGoAnywhereAndTheThumbStays() = runComposeUiTest {
        val state = LazyListState()
        area { UnevenList(state, count = 3000) }
        onNodeWithTag("area").performMouseInput { moveTo(Offset(392f, 20f)); press() }
        for (step in 1..8) {
            onNodeWithTag("area").performMouseInput { moveBy(Offset(0f, 37f)) }
            waitForIdle()
            val held = thumb()!!
            onNodeWithTag("area").performMouseInput { release() }
            waitForIdle()
            near(held.first, thumb()!!.first, message = "step $step:")
            onNodeWithTag("area").performMouseInput { press() }
        }
        assertTrue(runOnIdle { state.firstVisibleItemIndex } > 2000)
    }

    @Test
    fun equalRowsAreExact() = runComposeUiTest {
        val state = LazyListState()
        area {
            KuiScrollArea(vertical = state) {
                LazyColumn(state = state, contentPadding = PaddingValues(top = 30.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(100) { Box(Modifier.fillMaxWidth().height(36.dp)) }
                }
            }
        }
        val position = kuiScrollPosition(state)
        val content = 100 * 40f - 4 + 40
        for (dp in listOf(0f, 7f, 35f, 480f, 2000f, content - 200)) {
            scroll(state, dp * 2 - runOnIdle { position.fraction * (content - 200) * 2 })
            near(dp / (content - 200), runOnIdle { position.fraction }, 0.0005f)
            near(200 / content, runOnIdle { position.visible }, 0.0005f)
        }
    }

    @Test
    fun stickyHeadersDoNotConfuseIt() = runComposeUiTest {
        val state = LazyListState()
        area {
            KuiScrollArea(vertical = state) {
                LazyColumn(state = state) {
                    for (group in 0 until 8) {
                        stickyHeader { Box(Modifier.fillMaxWidth().height(30.dp)) }
                        items(10) { Box(Modifier.fillMaxWidth().height(20.dp)) }
                    }
                }
            }
        }
        val position = kuiScrollPosition(state)
        var last = 0f
        scrollToEnd(state, 7f) {
            val now = position.fraction
            assertTrue(now >= last && now - last < 0.01f, "from $last to $now")
            last = now
        }
        assertEquals(1f, last)
    }

    @Test
    fun gridsWithAHeadingAcrossAllColumns() = runComposeUiTest {
        val state = LazyGridState()
        area {
            KuiScrollArea(vertical = state) {
                LazyVerticalGrid(GridCells.Fixed(3), state = state, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (group in 0 until 5) {
                        item(span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.height(24.dp)) }
                        items(11) { Box(Modifier.height((40 + it % 4 * 15).dp)) }
                    }
                }
            }
        }
        val position = kuiScrollPosition(state)
        var last = runOnIdle { position.fraction }
        assertEquals(0f, last)
        scrollToEnd(state, 8f) {
            val now = position.fraction
            assertTrue(now >= last && now - last < 0.03f, "from $last to $now")
            last = now
        }
        assertEquals(1f, last)
        for (target in listOf(0.7f, 0.31f, 0f, 1f)) {
            runOnIdle { scope.launch { position.scrollTo(target) } }
            near(target, runOnIdle { position.fraction }, 0.005f)
        }
    }

    @Test
    fun rightToLeft() = runComposeUiTest {
        val vertical = ScrollState(0)
        val horizontal = ScrollState(0)
        area(LayoutDirection.Rtl) {
            KuiScrollArea(vertical = vertical, horizontal = horizontal) {
                Box(Modifier.verticalScroll(vertical).horizontalScroll(horizontal)) { Box(Modifier.size(800.dp)) }
            }
        }
        // What is on the right is the start of the horizontal bar.
        near(194, thumb(inset = 196)!!.first)
        near(2, thumb(inset = 4)!!.first)
        near(197, thumb(vertical = false)!!.last)
        // Towards the end, which is on the left.
        onNodeWithTag("area").performMouseInput {
            moveTo(Offset(380f, 392f))
            press()
            moveBy(Offset(-1000f, 0f))
            release()
        }
        waitForIdle()
        assertEquals(horizontal.maxValue, horizontal.value)
        // The corner belongs to neither.
        near(14, thumb(vertical = false)!!.first)
    }

    @Test
    fun lazyRowInRightToLeft() = runComposeUiTest {
        val state = LazyListState()
        area(LayoutDirection.Rtl) {
            KuiScrollArea(vertical = null, horizontal = state) {
                LazyRow(state = state) { items(20) { Box(Modifier.size(50.dp)) } }
            }
        }
        near(197, thumb(vertical = false)!!.last)
        onNodeWithTag("area").performMouseInput { moveTo(Offset(10f, 392f)); press(); release() }
        mainClock.advanceTimeBy(1000)
        waitForIdle()
        near(180, runOnIdle { state.firstVisibleItemIndex * 50 + state.firstVisibleItemScrollOffset / 2 })
    }

    @Test
    fun listThatStartsAtTheBottom() = runComposeUiTest {
        val state = LazyListState()
        area {
            KuiScrollArea(vertical = state) {
                LazyColumn(state = state, reverseLayout = true) { items(20) { Box(Modifier.fillMaxWidth().height(50.dp)) } }
            }
        }
        near(197, thumb()!!.last)
        onNodeWithTag("area").performMouseInput {
            moveTo(Offset(392f, 380f))
            press()
            moveBy(Offset(0f, -1000f))
            release()
        }
        waitForIdle()
        assertFalse(state.canScrollForward)
        near(2, thumb()!!.first)
    }

    @Test
    fun withAFingerItShowsOnlyWhileScrollingAndLetsTouchesThrough() = runComposeUiTest {
        val state = ScrollState(0)
        var clicks = 0
        area {
            KuiScrollArea(state = state) {
                Box(Modifier.fillMaxWidth().height(800.dp).clickable(null, null) { clicks++ })
            }
        }
        onNodeWithTag("area").performTouchInput { down(center); up() }
        waitForIdle()
        assertEquals(1, clicks)
        mainClock.advanceTimeBy(1000)
        waitForIdle()
        assertNull(thumb())
        // On the edge, where the bar is.
        onNodeWithTag("area").performTouchInput { down(centerRight.copy(x = 392f)); up() }
        assertEquals(2, clicks)

        // Not waitForIdle: that would skip the scrolling.
        mainClock.autoAdvance = false
        runOnUiThread { scope.launch { state.animateScrollBy(300f, tween(400)) } }
        mainClock.advanceTimeBy(200)
        assertNotNull(thumb())
        assertEquals(3, onNodeWithTag("area").drawnColors()[60].count { !it.isCloseTo(colors.background) })
        mainClock.advanceTimeBy(2000)
        assertNull(thumb())
        mainClock.autoAdvance = true

        // The mouse is back.
        onNodeWithTag("area").performMouseInput { moveTo(center) }
        waitForIdle()
        assertNotNull(thumb())
    }

    @Test
    fun keyboardAndScreenReadersDoNotNoticeIt() = runComposeUiTest {
        var withBars by mutableStateOf(false)
        val state = ScrollState(0)
        val content = @Composable {
            Column(Modifier.verticalScroll(state)) {
                Box(Modifier.testTag("first").size(300.dp).clickable(null, null) { })
                Box(Modifier.testTag("last").size(300.dp).clickable(null, null) { })
            }
        }
        area { if (withBars) KuiScrollArea(vertical = state, content = content) else content() }
        fun SemanticsNode.tree(): String = config.toString() + children.joinToString(prefix = "[", postfix = "]") { it.tree() }
        fun tree() = onRoot(useUnmergedTree = true).fetchSemanticsNode().tree().replace(Regex("(action=|Lambda|@)[^,)\\]]*"), "")
        val before = tree()
        withBars = true
        waitForIdle()
        assertNotNull(thumb())
        assertEquals(before, tree())
        onNodeWithTag("first").focusFromKeyboard()
        onNodeWithTag("first").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("last").assertIsFocused()
    }

    @Test
    fun emptyListAndRowsThatAppear() = runComposeUiTest {
        val state = LazyListState()
        var count by mutableStateOf(0)
        area {
            KuiScrollArea(vertical = state) {
                LazyColumn(state = state) { items(count) { Box(Modifier.fillMaxWidth().height(50.dp)) } }
            }
        }
        assertNull(thumb())
        count = 8
        waitForIdle()
        near(98, thumb()!!.length)
        count = 1
        waitForIdle()
        assertNull(thumb())
    }

    @Test
    fun namesTheStateItCannotShow() {
        val message = assertFailsWith<IllegalArgumentException> { kuiScrollPosition(ScrollableState { 0f }) }.message
        assertTrue("LazyListState" in message!!, message)
    }
}
