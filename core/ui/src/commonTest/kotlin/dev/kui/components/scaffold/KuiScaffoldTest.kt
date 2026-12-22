package dev.kui.components.scaffold

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.text.KuiText
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiScaffoldTest {

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun navigation(selected: String = "Inbox", onSelect: (String) -> Unit = {}) =
        listOf("Inbox", "Drafts", "Settings").map { page ->
            KuiNavigationItem(
                label = page,
                selected = page == selected,
                onClick = { onSelect(page) },
                badge = if (page == "Inbox") { { KuiCountBadge("3", contentDescription = "3 unread") } } else null,
            ) { Box(Modifier.testTag("$page-icon").size(20.dp)) }
        }

    private fun ComposeUiTest.setWindow(
        width: () -> Dp,
        height: Dp = 700.dp,
        direction: LayoutDirection = LayoutDirection.Ltr,
        motion: KuiMotion = KuiMotion(0, 0),
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(direction = direction) {
            KuiTheme(KuiAppearance.Light, motion = motion) {
                // Larger than the test window at some widths, and aligned to its start.
                Box(Modifier.fillMaxSize(), Alignment.TopStart) {
                    Box(Modifier.testTag("window").requiredSize(width(), height)) { content() }
                }
            }
        }
    }

    /** Bounds inside the window, whose own position depends on its size. */
    private fun ComposeUiTest.bounds(tag: String): DpRect {
        val window = onNodeWithTag("window").getUnclippedBoundsInRoot()
        val node = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
        return DpRect(node.left - window.left, node.top - window.top, node.right - window.left, node.bottom - window.top)
    }

    @Composable
    private fun Page(onLayout: (KuiScaffoldLayout) -> Unit = {}) {
        val layout = LocalKuiScaffoldLayout.current
        SideEffect { onLayout(layout) }
        Box(Modifier.testTag("page").fillMaxSize().background(Color.White))
    }

    @Test
    fun oneListBecomesThreeKindsOfNavigation() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        var selected by mutableStateOf("Inbox")
        var layout: KuiScaffoldLayout? = null
        setWindow({ width }) {
            KuiScaffold(
                navigation = navigation(selected) { selected = it },
                sidebarHeader = { KuiText("Header") },
                sidebarFooter = { KuiText("Footer") },
                sidebarContent = { KuiText("More") },
            ) { Page { layout = it } }
        }
        val page = { bounds("page") }

        for ((value, expected) in listOf(
            360.dp to KuiScaffoldLayout.Narrow,
            599.dp to KuiScaffoldLayout.Narrow,
            600.dp to KuiScaffoldLayout.Medium,
            1023.dp to KuiScaffoldLayout.Medium,
            1024.dp to KuiScaffoldLayout.Wide,
            1600.dp to KuiScaffoldLayout.Wide,
        )) {
            width = value
            waitForIdle()
            assertEquals(expected, layout, "at $value")
            assertEquals(value, page().right)
            onAllNodes(isTab).assertCountEquals(3)
            val start = when (expected) {
                KuiScaffoldLayout.Narrow -> 0.dp
                KuiScaffoldLayout.Medium -> 52.dp
                KuiScaffoldLayout.Wide -> 256.dp
            }
            assertEquals(start, page().left, "at $value")
            assertEquals(expected == KuiScaffoldLayout.Narrow, page().bottom < 700.dp)
            val inSidebar = if (expected == KuiScaffoldLayout.Narrow) 0 else 1
            for (text in listOf("Header", "Footer", "More")) onAllNodes(hasText(text)).assertCountEquals(inSidebar)
        }

        // The window of the test is 1024dp wide.
        width = 1024.dp
        waitForIdle()
        onNode(isTab and hasText("Drafts")).performClick()
        assertEquals("Drafts", selected)
        width = 700.dp
        waitForIdle()
        onNode(isTab and hasContentDescription("Settings")).performClick()
        assertEquals("Settings", selected)
    }

    @Test
    fun breakpointsCanBeChanged() = runComposeUiTest {
        var breakpoints by mutableStateOf(KuiScaffoldBreakpoints(medium = 300.dp, wide = 400.dp))
        var layout: KuiScaffoldLayout? = null
        setWindow({ 360.dp }) {
            KuiScaffold(navigation = navigation(), breakpoints = breakpoints) { Page { layout = it } }
        }
        assertEquals(KuiScaffoldLayout.Medium, layout)
        breakpoints = KuiScaffoldBreakpoints(medium = 0.dp, wide = 0.dp)
        waitForIdle()
        assertEquals(KuiScaffoldLayout.Wide, layout)
        breakpoints = KuiScaffoldBreakpoints(medium = Dp.Infinity, wide = Dp.Infinity)
        waitForIdle()
        assertEquals(KuiScaffoldLayout.Narrow, layout)
    }

    @Test
    fun resizingKeepsStateAndScrollPosition() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        var started = 0
        var composed = 0
        setWindow({ width }) {
            KuiScaffold(navigation = navigation()) { padding ->
                var count by remember { mutableIntStateOf(0) }
                val list = rememberLazyListState()
                LaunchedEffect(Unit) { started++ }
                SideEffect { composed++ }
                LazyColumn(Modifier.testTag("list").fillMaxSize(), list, padding) {
                    item { KuiText("Count $count", Modifier.height(40.dp)) }
                    items(100) { Box(Modifier.testTag("row $it").fillMaxWidth().height(40.dp)) }
                }
                Box(Modifier.testTag("add").size(20.dp).clickable { count++ })
                KuiText("$count clicks, row ${list.firstVisibleItemIndex}")
            }
        }
        onNodeWithTag("add").performClick()
        onNodeWithTag("list").performScrollToIndex(30)
        onNodeWithText("1 clicks, row 30").assertExists()

        val before = composed
        for (value in listOf(420, 500, 590)) {
            width = value.dp
            waitForIdle()
        }
        assertEquals(before, composed, "a resize without a new layout does not compose the page again")

        for (value in listOf(700, 1200, 1600, 800, 360)) {
            width = value.dp
            waitForIdle()
            onNodeWithText("1 clicks, row 30").assertExists()
        }
        assertEquals(1, started)
    }

    @Test
    fun rotationRestoresSavedState() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        var registry by mutableStateOf(SaveableStateRegistry(emptyMap()) { true })
        var shown by mutableStateOf(true)
        setWindow({ width }) {
            if (shown) CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                KuiScaffold(navigation = navigation()) { padding ->
                    var count by rememberSaveable { mutableIntStateOf(0) }
                    val list = rememberLazyListState()
                    LazyColumn(Modifier.testTag("list").fillMaxSize(), list, padding) {
                        items(100) { Box(Modifier.fillMaxWidth().height(40.dp)) }
                    }
                    Box(Modifier.testTag("add").size(20.dp).clickable { count++ })
                    KuiText("$count clicks, row ${list.firstVisibleItemIndex}")
                }
            }
        }
        onNodeWithTag("add").performClick()
        onNodeWithTag("list").performScrollToIndex(12)

        // What Android does when it creates the activity again.
        val saved = runOnIdle { registry.performSave() }
        shown = false
        waitForIdle()
        width = 800.dp
        registry = SaveableStateRegistry(saved) { true }
        shown = true
        waitForIdle()
        onNodeWithText("1 clicks, row 12").assertExists()
        assertEquals(52.dp, bounds("list").left)
    }

    @Test
    fun crossingABreakpointMovesThePageWithoutAJump() = runComposeUiTest {
        var width by mutableStateOf(590.dp)
        mainClock.autoAdvance = false
        setWindow({ width }, motion = KuiMotion()) {
            KuiScaffold(navigation = navigation()) { Page() }
        }
        mainClock.advanceTimeByFrame()
        val bottom = bounds("page").bottom
        for ((target, start, end) in listOf(
            Triple(610.dp, 0.dp, 52.dp),
            Triple(1030.dp, 52.dp, 256.dp),
            Triple(1010.dp, 256.dp, 52.dp),
            Triple(590.dp, 52.dp, 0.dp),
        )) {
            width = target
            val lefts = List(18) {
                mainClock.advanceTimeByFrame()
                // Nothing between the navigation and the page, and nothing behind the edge.
                assertEquals(target, bounds("page").right)
                bounds("page").left
            }
            val steps = (listOf(start) + lefts).zipWithNext { a, b -> (b - a).value }
            assertEquals(end, lefts.last(), "to $target")
            assertTrue(steps.all { it >= 0f } || steps.all { it <= 0f }, "moves back and forth: $lefts")
            assertTrue(steps.maxOf { abs(it) } < abs((end - start).value) / 3, "jumps: $lefts")
        }
        assertEquals(bottom, bounds("page").bottom)
    }

    @Test
    fun aLayoutIsThereInTheFirstFrame() = runComposeUiTest {
        mainClock.autoAdvance = false
        setWindow({ 1200.dp }, motion = KuiMotion()) {
            KuiScaffold(navigation = navigation()) { Page() }
        }
        assertEquals(256.dp, bounds("page").left)
        assertEquals(700.dp, bounds("page").bottom)
    }

    @Test
    fun tabBarCanBeHidden() = runComposeUiTest {
        var shown by mutableStateOf(true)
        setWindow({ 360.dp }) {
            KuiScaffold(navigation = navigation(), showTabBar = shown) { Page() }
        }
        assertTrue(bounds("page").bottom < 700.dp)
        shown = false
        waitForIdle()
        assertEquals(700.dp, bounds("page").bottom)
        onAllNodes(isTab).assertCountEquals(0)
    }

    @Test
    fun theSidebarSlidesInOverANarrowWindow() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        var selected by mutableStateOf("Inbox")
        var open by mutableStateOf(false)
        setWindow({ width }) {
            KuiScaffold(
                navigation = navigation(selected) { selected = it },
                showTabBar = false,
                sidebarOpen = open,
                onSidebarDismissRequest = { open = false },
                sidebarHeader = { KuiText("Header") },
            ) { Page() }
        }
        onAllNodes(isTab).assertCountEquals(0)
        open = true
        waitForIdle()
        onAllNodes(isTab).assertCountEquals(3)
        onNodeWithText("Header").assertExists()
        assertEquals(DpRect(0.dp, 0.dp, 360.dp, 700.dp), bounds("page"))
        onNode(isTab and hasText("Drafts")).performClick()
        assertEquals("Drafts", selected)
        assertEquals(false, open)
        onAllNodes(isTab).assertCountEquals(0)

        // Next to the one with icons only.
        width = 700.dp
        open = true
        waitForIdle()
        onNode(isTab and hasText("Drafts")).assertExists()
        // A wide window shows the labels anyway, and the sidebar is not there again afterwards.
        width = 1024.dp
        waitForIdle()
        assertEquals(false, open)
        onAllNodes(isTab).assertCountEquals(3)
    }

    @Test
    fun aWideSidebarCanBeCollapsed() = runComposeUiTest {
        var collapsed by mutableStateOf(false)
        setWindow({ 1200.dp }) {
            KuiScaffold(navigation = navigation(), sidebarCollapsed = collapsed) { Page() }
        }
        assertEquals(256.dp, bounds("page").left)
        collapsed = true
        waitForIdle()
        assertEquals(52.dp, bounds("page").left)
    }

    @Test
    fun theWidthOfTheSidebarCanBeChanged() = runComposeUiTest {
        var window by mutableStateOf(1024.dp)
        var sidebar by mutableStateOf(200.dp)
        setWindow({ window }) { KuiScaffold(navigation = navigation(), sidebarWidth = sidebar) { Page() } }
        assertEquals(200.dp, bounds("page").left)
        sidebar = 320.dp
        assertEquals(320.dp, bounds("page").left)
        window = 800.dp
        assertEquals(52.dp, bounds("page").left, "with icons only")
    }

    @Test
    fun topBarIsNextToTheSidebarAndAboveThePage() = runComposeUiTest {
        setWindow({ 1200.dp }) {
            KuiScaffold(
                navigation = navigation(),
                topBar = { KuiTopBar(Modifier.testTag("bar")) { KuiTopBarTitle("Inbox") } },
            ) { Page() }
        }
        assertEquals(DpRect(256.dp, 0.dp, 1200.dp, 56.dp), bounds("bar"))
        assertEquals(DpRect(256.dp, 56.dp, 1200.dp, 700.dp), bounds("page"))
    }

    @Test
    fun theTabKeyReachesTheTopBarBeforeThePage() = runComposeUiTest {
        lateinit var focus: FocusManager
        setWindow({ 360.dp }) {
            focus = LocalFocusManager.current
            KuiScaffold(
                navigation = navigation(),
                topBar = { Box(Modifier.testTag("bar").size(40.dp).focusable()) },
            ) { Box(Modifier.testTag("body").size(40.dp).focusable()) }
        }
        for (tag in listOf("bar", "body")) {
            runOnUiThread { focus.moveFocus(FocusDirection.Next) }
            onNodeWithTag(tag).assertIsFocused()
        }
    }

    @Test
    fun aScaffoldInAPageFollowsTheOuterOne() = runComposeUiTest {
        var layout: KuiScaffoldLayout? = null
        setWindow({ 1100.dp }) {
            KuiScaffold(navigation = navigation()) {
                KuiScaffold(topBar = { KuiTopBar { KuiTopBarTitle("Inbox") } }) { Page { layout = it } }
            }
        }
        // The page itself is only 844dp wide.
        assertEquals(844.dp, bounds("page").width)
        assertEquals(KuiScaffoldLayout.Wide, layout)
        assertEquals(56.dp, bounds("page").top)
    }

    @Test
    fun rightToLeftPutsTheSidebarAtTheRight() = runComposeUiTest {
        setWindow({ 800.dp }, direction = LayoutDirection.Rtl) {
            KuiScaffold(navigation = navigation()) { Page() }
        }
        assertEquals(0.dp, bounds("page").left)
        assertEquals((800 - 52).dp, bounds("page").right)
        assertTrue(bounds("Inbox-icon").left > (800 - 52).dp)
    }

    @Test
    fun withoutNavigationThePageFillsTheWindow() = runComposeUiTest {
        setWindow({ 360.dp }, height = 640.dp) { KuiScaffold { Page() } }
        assertEquals(DpRect(0.dp, 0.dp, 360.dp, 640.dp), bounds("page"))
        onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun aWindowSmallerThanTheBarsDoesNotFail() = runComposeUiTest {
        var width by mutableStateOf(40.dp)
        setWindow({ width }, height = 40.dp) {
            KuiScaffold(
                navigation = navigation(),
                breakpoints = KuiScaffoldBreakpoints(medium = 45.dp, wide = 50.dp),
                topBar = { KuiTopBar { KuiTopBarTitle("Title") } },
            ) { Page() }
        }
        for (value in listOf(40.dp, 45.dp, 50.dp)) {
            width = value
            waitForIdle()
            assertTrue(bounds("page").height >= 0.dp && bounds("page").width >= 0.dp, "at $value: ${bounds("page")}")
        }
    }

    @Test
    fun badgesAreReadInEveryLayout() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        setWindow({ width }) { KuiScaffold(navigation = navigation()) { Page() } }
        onNode(isTab and hasText("Inbox") and hasContentDescription("3 unread")).assertTextEquals("Inbox")
        width = 700.dp
        waitForIdle()
        onNode(isTab and hasContentDescription("Inbox") and hasContentDescription("3 unread")).assertExists()
        width = 1200.dp
        waitForIdle()
        onNode(isTab and hasText("Inbox") and hasContentDescription("3 unread")).assertExists()
    }
}
