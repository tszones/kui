package dev.kui.components.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.clicksMoveTheFocus
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.launch

@OptIn(ExperimentalTestApi::class)
class KuiTabsTest {

    private val light = KuiThemeDefaults.lightColors
    private val names = listOf("One", "Two", "Three", "Four")
    private val many = List(20) { "Section $it" }

    private fun ComposeUiTest.setTabs(
        width: Dp = 360.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        motion: KuiMotion = KuiMotion(0, 0),
        sizes: KuiControlSizes = KuiControlSizes.Default,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(KuiAppearance.Light, motion = motion, controlSizes = sizes) {
                Column(Modifier.requiredWidth(width).background(Color.White)) { content() }
            }
        }
    }

    @Composable
    private fun Tabs(
        selected: String,
        onSelect: (String) -> Unit = {},
        names: List<String> = this.names,
        modifier: Modifier = Modifier,
        variant: KuiTabsVariant = KuiTabsVariant.Default,
        activateOnFocus: Boolean = true,
        disabled: Set<String> = emptySet(),
    ) = KuiTabs(modifier.testTag("bar"), variant, activateOnFocus) {
        for (name in names) {
            KuiTab(name == selected, { onSelect(name) }, name, Modifier.testTag(name), enabled = name !in disabled)
        }
    }

    private fun ComposeUiTest.press(key: Key) = onNode(isFocused()).performKeyInput { pressKey(key) }

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    /** Left and right end of the line of [KuiTabsVariant.Line] in the window, in dp. Null when there is none. */
    private fun ComposeUiTest.line(): Pair<Int, Int>? {
        val start = bounds("bar").left.value.toInt()
        val row = onNodeWithTag("bar").drawnColors().let { it[it.size - 2] }
        val dark = row.indices.filter { row[it].isCloseTo(light.foreground) }
        return if (dark.isEmpty()) null else start + dark.first() to start + dark.last() + 1
    }

    @Test
    fun tabsAreReadWithTheirNameRoleAndState() = runComposeUiTest {
        var tab by mutableStateOf("One")
        setTabs { Tabs(tab, { tab = it }) }
        // Compose derives "2 of 4" from the group and the selected state of its members.
        onNodeWithTag("bar").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
        onNodeWithTag("One")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertTextEquals("One")
            .assertIsSelected()
        onNodeWithTag("Two").assertIsNotSelected().performClick()
        onNodeWithTag("Two").assertIsSelected()
        onNodeWithTag("One").assertIsNotSelected()
    }

    @Test
    fun theBarIsOneStopForTabAtTheSelectedTab() = runComposeUiTest {
        setTabs {
            Box(Modifier.testTag("before").size(10.dp).focusable())
            Tabs("Three")
            Box(Modifier.testTag("after").size(10.dp).focusable())
        }
        onNodeWithTag("before").focusFromKeyboard()
        press(Key.Tab)
        onNodeWithTag("Three").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("after").assertIsFocused()
        onNode(isFocused()).performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        onNodeWithTag("Three").assertIsFocused()
        onNode(isFocused()).performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        onNodeWithTag("before").assertIsFocused()
    }

    @Test
    fun tabEntersAtTheFirstEnabledTabWhenTheSelectedOneCannotHaveTheFocus() = runComposeUiTest {
        var selected by mutableStateOf("none")
        setTabs {
            Box(Modifier.testTag("before").size(10.dp).focusable())
            Tabs(selected, disabled = setOf("One", "Three"))
        }
        for (name in listOf("none", "Three")) {
            selected = name
            waitForIdle()
            onNodeWithTag("before").focusFromKeyboard()
            press(Key.Tab)
            onNodeWithTag("Two").assertIsFocused()
        }
    }

    @Test
    fun arrowKeysSelectGoRoundAndSkipDisabledTabs() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            var tab by mutableStateOf("One")
            setTabs(direction = direction) { Tabs(tab, { tab = it }, disabled = setOf("Two")) }
            val forward = if (direction == LayoutDirection.Ltr) Key.DirectionRight else Key.DirectionLeft
            val back = if (direction == LayoutDirection.Ltr) Key.DirectionLeft else Key.DirectionRight
            fun arrives(key: Key, at: String) {
                press(key)
                onNodeWithTag(at).assertIsFocused().assertIsSelected()
            }
            onNodeWithTag("Two").assertIsNotEnabled().performClick()
            assertEquals("One", tab)
            onNodeWithTag("One").focusFromKeyboard()
            arrives(forward, "Three")
            arrives(forward, "Four")
            arrives(forward, "One")
            arrives(back, "Four")
            arrives(back, "Three")
            arrives(Key.MoveHome, "One")
            arrives(Key.MoveEnd, "Four")
            arrives(Key.PageUp, "One")
            arrives(Key.PageDown, "Four")
            // Up and down are for the page.
            arrives(Key.DirectionUp, "Four")
            arrives(Key.DirectionDown, "Four")
        }
    }

    @Test
    fun shortcutsWithArrowKeysAreLeftToTheApp() = runComposeUiTest {
        var tab by mutableStateOf("One")
        setTabs { Tabs(tab, { tab = it }) }
        onNodeWithTag("One").focusFromKeyboard()
        for (modifier in listOf(Key.CtrlLeft, Key.AltLeft, Key.MetaLeft)) {
            onNode(isFocused()).performKeyInput { withKeyDown(modifier) { pressKey(Key.MoveEnd) } }
            assertEquals("One", tab)
        }
    }

    @Test
    fun withoutActivateOnFocusTheKeysMoveTheFocusAndEnterSelects() = runComposeUiTest {
        var tab by mutableStateOf("One")
        setTabs {
            Tabs(tab, { tab = it }, activateOnFocus = false)
            Box(Modifier.testTag("after").size(10.dp).focusable())
        }
        onNodeWithTag("One").focusFromKeyboard()
        press(Key.DirectionRight)
        onNodeWithTag("Two").assertIsFocused().assertIsNotSelected()
        press(Key.Enter)
        onNodeWithTag("Two").assertIsSelected()
        press(Key.DirectionRight)
        press(Key.Spacebar)
        assertEquals("Three", tab)
        press(Key.DirectionRight)
        onNodeWithTag("Four").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("after").assertIsFocused()
        onNode(isFocused()).performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        // Like on the web, the way back leads to the selected tab, not to the one that had the focus.
        onNodeWithTag("Three").assertIsFocused()
    }

    @Test
    fun arrowKeysGoOnFromAClickedTab() = runComposeUiTest {
        var tab by mutableStateOf("One")
        setTabs {
            Box(Modifier.testTag("before").size(10.dp).focusable())
            Tabs(tab, { tab = it })
        }
        onNodeWithTag("before").focusFromKeyboard()
        onNodeWithTag("Three").performMouseInput { click() }
        // On Android and iOS, a click leaves the focus where it is, for every control. There, Tab goes to the clicked tab.
        if (!clicksMoveTheFocus) press(Key.Tab)
        onNodeWithTag("Three").assertIsFocused()
        press(Key.DirectionRight)
        assertEquals("Four", tab)
    }

    @Test
    fun theSelectedTabCanBeClickedAgain() = runComposeUiTest {
        var clicks = 0
        setTabs { Tabs("One", { clicks++ }) }
        onNodeWithTag("One").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun theFieldIsBehindTheSelectedTab() = runComposeUiTest {
        var tab by mutableStateOf("One")
        setTabs { Tabs(tab, names = names) }
        fun behind(name: String) = onNodeWithTag(name).drawnColors()[8][8]
        assertTrue(behind("One").isCloseTo(light.background))
        assertTrue(behind("Three").isCloseTo(light.muted))
        tab = "Three"
        waitForIdle()
        assertTrue(behind("One").isCloseTo(light.muted))
        assertTrue(behind("Three").isCloseTo(light.background))
        tab = "none"
        waitForIdle()
        assertTrue(names.all { behind(it).isCloseTo(light.muted) })
    }

    @Test
    fun theLineSlidesAndNeverJumps() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            var tab by mutableStateOf("One")
            setTabs(direction = direction, motion = KuiMotion()) { Tabs(tab, variant = KuiTabsVariant.Line) }
            waitForIdle()
            fun end(name: String) = bounds(name).let { it.left.value.toInt() to it.right.value.toInt() }
            assertEquals(end("One"), line(), "in the first frame")

            mainClock.autoAdvance = false
            var last = line()!!
            val steps = mutableListOf<Int>()
            fun frames(count: Int) = repeat(count) {
                mainClock.advanceTimeByFrame()
                waitForIdle()
                val now = line()!!
                steps += abs(now.first - last.first)
                last = now
            }
            // Turns round and goes on elsewhere, each time before it has arrived.
            tab = "Four"
            frames(5)
            assertTrue(last != end("One") && last != end("Four"), "is on its way, at $last")
            tab = "One"
            frames(4)
            tab = "Three"
            frames(3)
            tab = "Two"
            frames(15)
            assertEquals(end("Two"), last)
            // The whole bar is about 240dp. A jump would cover the distance between two tabs in a frame.
            assertTrue(steps.max() < 45, "steps of the line: $steps")
        }
    }

    @Test
    fun theLineFollowsATabThatChangesItsWidthOnTheWay() = runComposeUiTest {
        var tab by mutableStateOf("One")
        var first by mutableStateOf("One")
        setTabs(motion = KuiMotion()) {
            KuiTabs(Modifier.testTag("bar"), KuiTabsVariant.Line) {
                KuiTab(tab == "One", {}, first)
                KuiTab(tab == "Two", {}, "Two", Modifier.testTag("Two"))
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        tab = "Two"
        repeat(5) { mainClock.advanceTimeByFrame() }
        first = "A longer name"
        repeat(20) { mainClock.advanceTimeByFrame() }
        waitForIdle()
        assertEquals(bounds("Two").left.value.toInt(), line()!!.first)
        // Without a new selection it stays under its tab in the same frame.
        first = "One"
        mainClock.advanceTimeByFrame()
        waitForIdle()
        assertEquals(bounds("Two").left.value.toInt(), line()!!.first)
    }

    @Test
    fun theLineIsWhereThePositionSays() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            var position by mutableStateOf(0f)
            setTabs(direction = direction) {
                KuiTabs(Modifier.testTag("bar"), KuiTabsVariant.Line, position = { position }) {
                    names.forEach { KuiTab(false, {}, it, Modifier.testTag(it)) }
                }
            }
            waitForIdle()
            fun left(name: String) = bounds(name).left.value
            assertEquals(left("One").toInt(), line()!!.first)
            position = 0.5f
            waitForIdle()
            assertEquals((left("One") + left("Two")) / 2, line()!!.first.toFloat(), 1.5f)
            // A pager that is pulled over its end reports positions outside of the tabs.
            position = 9f
            waitForIdle()
            assertEquals(left("Four").toInt(), line()!!.first)
            position = -1f
            waitForIdle()
            assertEquals(left("One").toInt(), line()!!.first)
        }
    }

    @Test
    fun withAPagerTheLineFollowsTheFingerAndSlidesToDistantPages() = runComposeUiTest {
        lateinit var pager: PagerState
        setTabs(motion = KuiMotion()) {
            pager = rememberPagerState { names.size }
            val scope = rememberCoroutineScope()
            KuiTabs(
                modifier = Modifier.testTag("bar"),
                variant = KuiTabsVariant.Line,
                position = { pager.currentPage + pager.currentPageOffsetFraction },
            ) {
                names.forEachIndexed { index, name ->
                    KuiTab(
                        selected = pager.targetPage == index,
                        onClick = { scope.launch { pager.animateScrollToPage(index) } },
                        label = name,
                        modifier = Modifier.testTag(name),
                    )
                }
            }
            HorizontalPager(pager, Modifier.testTag("pager").fillMaxWidth()) {
                Box(Modifier.fillMaxWidth()) { BasicText("Page $it") }
            }
        }
        waitForIdle()
        fun left(name: String) = bounds(name).left.value
        onNodeWithTag("pager").performTouchInput {
            down(center)
            moveBy(Offset(-viewConfiguration.touchSlop, 0f))
            moveBy(Offset(-width / 4f, 0f))
        }
        waitForIdle()
        val between = line()!!.first.toFloat()
        assertTrue(between > left("One") + 4 && between < left("Two") - 4, "$between is between the tabs")
        onNodeWithTag("pager").performTouchInput {
            moveBy(Offset(-width / 2f, 0f))
            up()
        }
        waitForIdle()
        onNodeWithTag("Two").assertIsSelected()
        assertEquals(left("Two").toInt(), line()!!.first)

        // The pager skips pages on the way back from the last to the first.
        onNodeWithTag("Four").performClick()
        waitForIdle()
        mainClock.autoAdvance = false
        onNodeWithTag("One").performClick()
        var last = line()!!.first
        val steps = mutableListOf<Int>()
        repeat(60) {
            mainClock.advanceTimeByFrame()
            waitForIdle()
            val now = line()!!.first
            steps += abs(now - last)
            last = now
        }
        assertEquals(left("One").toInt(), last)
        assertTrue(steps.max() < 50, "steps of the line: $steps")
    }

    @Test
    fun theSelectedTabIsInViewInTheFirstFrameAndAfterEachChange() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            var tab by mutableStateOf("Section 12")
            var width by mutableStateOf(300.dp)
            mainClock.autoAdvance = false
            setContent {
                TestWindow(direction = direction) {
                    KuiTheme(KuiAppearance.Light) {
                        Column(Modifier.requiredWidth(width)) { Tabs(tab, { tab = it }, many) }
                    }
                }
            }
            fun check(note: String) {
                waitForIdle()
                val bar = bounds("bar")
                val at = bounds(tab)
                assertTrue(at.left >= bar.left && at.right <= bar.right, "$direction $tab $note: $at in $bar")
            }
            check("in the first frame")
            // The next one looks in, so that there is something to click on.
            val bar = bounds("bar")
            val next = bounds("Section 13")
            assertTrue(next.left < bar.right - 16.dp && next.right > bar.left + 16.dp, "$direction: $next in $bar")

            mainClock.autoAdvance = true
            for (name in listOf("Section 19", "Section 0", "Section 7")) {
                tab = name
                check("after a change")
            }
            width = 150.dp
            check("in a narrow window")
        }
    }

    @Test
    fun quickTapsWithAFingerAllSelect() {
        for (names in listOf(names, many)) runComposeUiTest {
            var tab by mutableStateOf(names[0])
            setTabs(motion = KuiMotion()) { Tabs(tab, { tab = it }, names) }
            waitForIdle()
            mainClock.autoAdvance = false
            // The mark and the bar still move when the next tap comes.
            for (at in listOf(2, 1, 0, 2, 1)) {
                onNodeWithTag(names[at]).performTouchInput { down(center); advanceEventTime(20); up() }
                repeat(2) { mainClock.advanceTimeByFrame() }
                assertEquals(names[at], tab)
            }
            mainClock.autoAdvance = true
            waitForIdle()
            val bar = bounds("bar")
            bounds(names[1]).let { assertTrue(it.left >= bar.left && it.right <= bar.right, "$it in $bar") }
        }
    }

    @Test
    fun aRestoredScrollPositionIsKeptWhenTheSelectedTabIsInView() = runComposeUiTest {
        setTabs {
            KuiTabs(Modifier.testTag("bar"), scrollState = rememberScrollState(60)) {
                many.forEach { KuiTab(it == "Section 2", {}, it, Modifier.testTag(it)) }
            }
        }
        waitForIdle()
        assertEquals(-57.dp, bounds("Section 0").left)
    }

    @Test
    fun theKeysScrollATabIntoViewThatIsOnlyFocused() = runComposeUiTest {
        setTabs(width = 300.dp) { Tabs("Section 0", names = many, activateOnFocus = false) }
        onNodeWithTag("Section 0").focusFromKeyboard()
        press(Key.MoveEnd)
        waitForIdle()
        assertTrue(bounds("Section 19").right <= bounds("bar").right)
    }

    @Test
    fun tabsShareTheWidthAndLongLabelsGetWhatTheyNeed() = runComposeUiTest {
        var tabs by mutableStateOf(names)
        setTabs(width = 306.dp) { Tabs("One", names = tabs, modifier = Modifier.fillMaxWidth()) }
        names.forEach { assertEquals(75.dp, bounds(it).width) }
        val long = "A much longer name"
        tabs = listOf("One", "Two", long)
        waitForIdle()
        assertEquals(bounds("One").width.value, bounds("Two").width.value, 1f)
        assertTrue(bounds(long).width > bounds("One").width)
        assertEquals(303.dp, bounds(long).right)
        assertFalse(layoutOf(long).hasVisualOverflow)
    }

    private fun ComposeUiTest.layoutOf(label: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.single()
    }

    @Test
    fun aLabelThatIsWiderThanTheBarEndsInAnEllipsis() = runComposeUiTest {
        val long = "All of the notifications that you have not read yet"
        setTabs(width = 200.dp, fontScale = 2f) { Tabs(long, names = listOf("One", long)) }
        assertTrue(layoutOf(long).isLineEllipsized(0))
        assertEquals(194.dp, bounds(long).width)
        // Android enlarges 14 sp less than other systems do, so the height differs. The text and its padding have to fit.
        val height = layoutOf(long).size.height.dp + 8.dp
        assertTrue(height > 36.dp, "taller than the smallest tab: $height")
        assertTrue(bounds("bar").height >= height, "grows with the text: ${bounds("bar").height}, not $height")
    }

    @Test
    fun noTabsAndOneTabWork() = runComposeUiTest {
        var tabs by mutableStateOf(emptyList<String>())
        setTabs { Tabs("One", names = tabs) }
        waitForIdle()
        tabs = listOf("One")
        onNodeWithTag("One").focusFromKeyboard()
        press(Key.DirectionRight)
        onNodeWithTag("One").assertIsFocused()
        assertTrue(onNodeWithTag("One").drawnColors()[8][8].isCloseTo(light.background))
    }

    @Test
    fun aRemovedAndAnAddedTabLeaveTheMarkUnderTheSelectedOne() = runComposeUiTest {
        var tabs by mutableStateOf(names)
        var tab by mutableStateOf("Three")
        setTabs { Tabs(tab, names = tabs, variant = KuiTabsVariant.Line) }
        fun check() {
            waitForIdle()
            assertEquals(bounds(tab).left.value.toInt(), line()!!.first)
        }
        check()
        tabs = names - "One"
        check()
        tabs = listOf("Zero") + names
        check()
        tabs = names - "Three"
        tab = "Four"
        check()
    }

    @Test
    fun aTabIsTallEnoughForAFinger() = runComposeUiTest {
        setTabs(sizes = KuiControlSizes.Touch) { Tabs("One") }
        assertTrue(bounds("One").height >= 40.dp)
    }

    @Test
    fun contentStartsAgainOrComesBackAsItWas() {
        for (keepState in listOf(false, true)) runComposeUiTest {
            var tab by mutableStateOf("One")
            setTabs {
                KuiTabContent(tab, Modifier.testTag("content"), keepState) { shown ->
                    var count by rememberSaveable { mutableIntStateOf(0) }
                    var visits by remember { mutableIntStateOf(0) }
                    Column {
                        BasicText("$shown $count $visits")
                        Tabs("", { count++; visits++ }, listOf("Add"))
                    }
                }
            }
            onNodeWithTag("Add").performClick()
            onNodeWithText("One 1 1").assertExists()
            tab = "Two"
            onNodeWithText("Two 0 0").assertExists()
            tab = "One"
            onNodeWithText(if (keepState) "One 1 0" else "One 0 0").assertExists()
        }
    }
}
