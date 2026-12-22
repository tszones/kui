package dev.kui.components.sidebar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestBack
import dev.kui.TestWindow
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.popupsAreInTheSameWindow
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.LocalKuiContentColor
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiSidebarTest {

    private val light = KuiThemeDefaults.lightColors
    private val pages = listOf("Inbox", "Drafts", "Sent")

    private fun ComposeUiTest.setSidebar(
        height: Dp = 600.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        systemBars: Boolean = false,
        controlSizes: KuiControlSizes = KuiControlSizes.Default,
        motion: KuiMotion = KuiMotion(0, 0),
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction, systemBars) {
            KuiTheme(KuiAppearance.Light, controlSizes = controlSizes, motion = motion) {
                Row(Modifier.width(700.dp).requiredHeight(height).background(Color.White)) { content() }
            }
        }
    }

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.press(key: Key) = onNode(isFocused()).performKeyInput { pressKey(key) }

    @Composable
    private fun Mail(
        selected: String = "Inbox",
        onSelect: (String) -> Unit = {},
        collapsed: Boolean = false,
        disabled: String? = null,
        names: List<String> = pages,
    ) {
        KuiSidebar(
            modifier = Modifier.testTag("sidebar"),
            collapsed = collapsed,
            header = { KuiSidebarItem("Acme", Modifier.testTag("header")) { Box(Modifier.size(20.dp)) } },
            footer = {
                KuiSidebarItem(
                    onClick = { onSelect("Account") },
                    label = "Maya Chen",
                    modifier = Modifier.testTag("user"),
                    description = "maya@example.com",
                ) { Box(Modifier.size(28.dp)) }
            },
        ) {
            KuiSidebarGroup("Mail", Modifier.testTag("group")) {
                for (page in names) {
                    KuiSidebarItem(
                        selected = page == selected,
                        onClick = { onSelect(page) },
                        label = page,
                        modifier = Modifier.testTag(page),
                        enabled = page != disabled,
                        badge = if (page == "Inbox") {
                            { KuiCountBadge("3", Modifier.testTag("badge"), contentDescription = "3 unread") }
                        } else {
                            null
                        },
                    ) { Box(Modifier.testTag("$page-icon").size(20.dp).background(LocalKuiContentColor.current)) }
                }
            }
        }
    }

    @Test
    fun itemsAreReadWithNameStateAndRole() = runComposeUiTest {
        var page by mutableStateOf("Inbox")
        setSidebar { Mail(page, { page = it }) }
        onNodeWithTag("Inbox")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertTextEquals("Inbox")
            .assertContentDescriptionEquals("3 unread")
            .assertIsSelected()
        onNodeWithTag("Drafts").assertIsNotSelected().performClick()
        onNodeWithTag("Drafts").assertIsSelected()
        onNodeWithTag("header").assertTextEquals("Acme").assertHasNoClickAction()
        onNodeWithText("Mail").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithTag("user")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertTextEquals("Maya Chen", "maya@example.com")
            .performClick()
        assertEquals("Account", page)
    }

    @Test
    fun collapsedItemsKeepTheirName() = runComposeUiTest {
        setSidebar { Mail(collapsed = true) }
        onNodeWithTag("Inbox").assertContentDescriptionEquals("Inbox", "3 unread").assertIsSelected()
        onNodeWithTag("user").assertContentDescriptionEquals("Maya Chen, maya@example.com")
        onNodeWithTag("header").assertContentDescriptionEquals("Acme")
    }

    private fun ComposeUiTest.assertTooltip(text: String?) {
        for (page in pages + "Maya Chen") {
            onAllNodes(hasText(page) and hasAnyAncestor(isPopup())).assertCountEquals(if (page == text) 1 else 0)
        }
    }

    @Test
    fun aCollapsedItemShowsItsNameToTheMouseAndTheKeyboard() = runComposeUiTest {
        var collapsed by mutableStateOf(true)
        setSidebar { Mail(collapsed = collapsed, disabled = "Sent") }
        assertTooltip(null)
        onNodeWithTag("Drafts").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(600)
        assertTooltip("Drafts")
        if (popupsAreInTheSameWindow) {
            val tooltip = onNode(hasText("Drafts") and hasAnyAncestor(isPopup())).getUnclippedBoundsInRoot()
            assertTrue(tooltip.left >= bounds("Drafts").right)
        }
        onNodeWithTag("Sent").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(600)
        assertTooltip("Sent")
        onNodeWithTag("Sent").performMouseInput { moveTo(Offset(400f, 0f)) }
        mainClock.advanceTimeBy(600)
        assertTooltip(null)

        onNodeWithTag("Inbox").focusFromKeyboard()
        assertTooltip("Inbox")
        press(Key.DirectionDown)
        assertTooltip("Drafts")

        collapsed = false
        waitForIdle()
        assertTooltip(null)
        press(Key.DirectionUp)
        onNodeWithTag("Inbox").assertIsFocused()
        assertTooltip(null)
    }

    @Test
    fun aSheetSlidesTheSidebarInFromTheStart() = runComposeUiTest {
        val back = TestBack()
        var open by mutableStateOf(false)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            back.Provide {
                TestWindow(direction = direction) {
                    KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                        Box(Modifier.testTag("page").fillMaxSize()) {
                            KuiSidebarToggle(!open, { open = !it }, Modifier.testTag("toggle"))
                            KuiSidebarSheet(open, { open = false }, Modifier.testTag("sheet"), title = "Pages") { Mail() }
                        }
                    }
                }
            }
        }
        val page = bounds("page")
        onNodeWithTag("sidebar").assertDoesNotExist()
        onNodeWithTag("toggle").focusFromKeyboard()
        press(Key.Enter)
        assertEquals(0.dp, bounds("sidebar").left)
        assertEquals(256.dp, bounds("sidebar").right)
        onNodeWithTag("sheet")
            .assertContentDescriptionEquals("Pages")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Pages"))
        back.press(this)
        onNodeWithTag("sidebar").assertDoesNotExist()
        onNodeWithTag("toggle").assertIsFocused()

        direction = LayoutDirection.Rtl
        open = true
        waitForIdle()
        assertEquals(page.right, bounds("sidebar").right)
        back.press(this)
        onNodeWithTag("sidebar").assertDoesNotExist()
    }

    @Test
    fun arrowsHomeAndEndMoveBetweenAllItemsAndStayInside() = runComposeUiTest {
        var page by mutableStateOf("Inbox")
        setSidebar {
            Mail(page, { page = it }, disabled = "Drafts")
            // Above the first and below the last item, where the arrow keys would find them.
            Column(Modifier.fillMaxHeight(), Arrangement.SpaceBetween) {
                KuiButton(onClick = {}, Modifier.testTag("above")) { KuiButtonText("Above") }
                KuiButton(onClick = {}, Modifier.testTag("below")) { KuiButtonText("Below") }
            }
        }
        onNodeWithTag("Inbox").focusFromKeyboard()
        press(Key.DirectionDown)
        onNodeWithTag("Sent").assertIsFocused()
        press(Key.DirectionDown)
        onNodeWithTag("user").assertIsFocused()
        press(Key.DirectionDown)
        onNodeWithTag("user").assertIsFocused()
        press(Key.MoveHome)
        onNodeWithTag("Inbox").assertIsFocused()
        press(Key.DirectionUp)
        onNodeWithTag("Inbox").assertIsFocused()
        press(Key.MoveEnd)
        onNodeWithTag("user").assertIsFocused()
        press(Key.DirectionUp)
        onNodeWithTag("Sent").assertIsFocused()
        assertEquals("Inbox", page, "focus alone does not change the page")
        press(Key.Enter)
        assertEquals("Sent", page)
        press(Key.Tab)
        onNodeWithTag("user").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("above").assertIsFocused()
    }

    @Test
    fun arrowsReachItemsThatAreScrolledOut() = runComposeUiTest {
        val many = List(40) { "Page $it" }
        setSidebar(height = 320.dp) { Mail(names = many) }
        onNodeWithTag("Page 0").focusFromKeyboard()
        repeat(39) { press(Key.DirectionDown) }
        onNodeWithTag("Page 39").assertIsFocused()
        waitForIdle()
        assertTrue(bounds("Page 39").bottom <= bounds("user").top)
        press(Key.MoveHome)
        onNodeWithTag("Page 0").assertIsFocused()
        waitForIdle()
        assertTrue(bounds("Page 0").top >= bounds("header").bottom)
        // The header and the footer stay in place.
        assertTrue(bounds("header").top == 8.dp && bounds("user").bottom == 312.dp)
    }

    @Test
    fun widthIsAnimatedAndIconsStayInPlace() = runComposeUiTest {
        var collapsed by mutableStateOf(false)
        mainClock.autoAdvance = false
        setSidebar(motion = KuiMotion()) { Mail(collapsed = collapsed) }
        onNodeWithTag("sidebar").assertWidthIsEqualTo(256.dp)
        val icon = bounds("Inbox-icon")
        val widths = mutableListOf(256.dp)
        val badge = mutableListOf(bounds("badge").left)
        for (target in listOf(true, false)) {
            collapsed = target
            repeat(16) {
                mainClock.advanceTimeByFrame()
                widths += bounds("sidebar").width
                badge += bounds("badge").left
                assertEquals(icon.left, bounds("Inbox-icon").left)
            }
            assertEquals(if (target) 52.dp else 256.dp, widths.last())
        }
        for (i in 1..16) assertTrue(widths[i] <= widths[i - 1] && badge[i] <= badge[i - 1], "frame $i of closing")
        for (i in 18..32) assertTrue(widths[i] >= widths[i - 1] && badge[i] >= badge[i - 1], "frame $i of opening")
        assertTrue(widths.count { it > 60.dp && it < 250.dp } > 8, "the width jumps")
    }

    @Test
    fun collapsedItemsLineUpWithOpenOnes() = runComposeUiTest {
        var collapsed by mutableStateOf(false)
        setSidebar { Mail(collapsed = collapsed) }
        val open = bounds("Drafts-icon").left
        collapsed = true
        waitForIdle()
        onNodeWithTag("sidebar").assertWidthIsEqualTo(52.dp)
        assertEquals(open, bounds("Drafts-icon").left)
        assertEquals(36.dp, bounds("Drafts").width)
        assertEquals(36.dp, bounds("Drafts").height)
        assertEquals(36.dp, bounds("user").height)
        val icon = bounds("Inbox-icon")
        val badge = bounds("badge")
        assertTrue(badge.right > icon.right && badge.top < icon.top)
    }

    @Test
    fun theEdgeCanBeDraggedAndMovedWithTheArrowKeys() = runComposeUiTest {
        var width by mutableStateOf(256.dp)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        setContent {
            TestWindow(direction = direction) {
                KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                    Row(Modifier.testTag("page").width(700.dp).requiredHeight(400.dp)) {
                        KuiSidebar(Modifier.testTag("sidebar"), width = width, onWidthChange = { width = it }) {
                            KuiSidebarGroup { KuiSidebarItem(true, {}, "Inbox", Modifier.testTag("Inbox")) { Box(Modifier.size(20.dp)) } }
                        }
                    }
                }
            }
        }
        fun drag(from: Float, by: Float) {
            onNodeWithTag("page").performMouseInput {
                moveTo(Offset(from, 200f))
                press()
                repeat(5) { moveBy(Offset(by / 5, 0f)) }
                release()
            }
            waitForIdle() // The last movement arrives in a coroutine.
        }
        drag(from = 252f, by = 50f)
        assertEquals(306.dp, width)
        onNodeWithTag("sidebar").assertWidthIsEqualTo(306.dp)
        drag(from = 302f, by = 300f)
        assertEquals(400.dp, width)
        drag(from = 396f, by = -390f)
        assertEquals(192.dp, width)

        onNodeWithTag("Inbox").focusFromKeyboard()
        press(Key.DirectionDown)
        onNodeWithTag("Inbox").assertIsFocused()
        onNodeWithTag("Inbox").performKeyInput {
            pressKey(Key.Tab)
            pressKey(Key.DirectionRight)
        }
        assertEquals(208.dp, width)

        direction = LayoutDirection.Rtl
        waitForIdle()
        drag(from = 700f - 204f, by = -40f)
        assertEquals(248.dp, width)
    }

    @Test
    fun selectedItemAndFocusRingAreVisible() = runComposeUiTest {
        setSidebar { Mail() }
        fun pixel(tag: String, x: Int) = onNodeWithTag(tag).drawnColors()[18][x]
        assertTrue(pixel("Inbox", 120).isCloseTo(light.accent))
        val resting = pixel("Drafts", 1)
        assertTrue(!resting.isCloseTo(light.ring))
        onNodeWithTag("Drafts").focusFromKeyboard()
        waitForIdle()
        assertTrue(pixel("Drafts", 1).isCloseTo(light.ring))
    }

    @Test
    fun aMouseClickShowsNoFocusRing() = runComposeUiTest {
        setSidebar { Mail() }
        fun edge() = onNodeWithTag("Drafts").drawnColors()[18][1]
        val resting = edge()
        onNodeWithTag("Drafts").performMouseInput { click(); moveTo(Offset(-20f, -20f)) }
        waitForIdle()
        assertTrue(edge().isCloseTo(resting), "a click shows ${edge()}")
    }

    @Test
    fun rowsAreTallEnoughForAFinger() = runComposeUiTest {
        setSidebar(controlSizes = KuiControlSizes.Touch) { Mail(collapsed = true) }
        assertEquals(40.dp, bounds("Drafts").height)
        onNodeWithTag("sidebar").assertWidthIsEqualTo(56.dp)
    }

    @Test
    fun longAndLargeLabelsStayInTheirRow() = runComposeUiTest {
        setSidebar(fontScale = 2f) {
            Mail(names = listOf("Inbox", "A very long name of a project that nobody can read"))
        }
        val item = bounds("A very long name of a project that nobody can read")
        val label = onNodeWithText("A very long", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(label.top >= item.top && label.bottom <= item.bottom && label.right <= item.right)
        assertTrue(label.height > 60.dp, "two lines are ${label.height}")
        val inbox = onNodeWithText("Inbox", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(inbox.right <= bounds("badge").left)
        val user = bounds("user")
        val email = onNodeWithText("maya@example.com", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(email.bottom <= user.bottom && user.bottom <= 600.dp)
    }

    @Test
    fun emptyGroupsAndSingleItemsWork() = runComposeUiTest {
        setSidebar {
            KuiSidebar {
                KuiSidebarGroup(modifier = Modifier.testTag("empty")) { }
                KuiSidebarGroup(modifier = Modifier.testTag("single")) {
                    KuiSidebarItem(true, {}, "Inbox", Modifier.testTag("Inbox")) { }
                }
            }
            KuiSidebar(Modifier.testTag("bare")) { }
        }
        assertEquals(0.dp, bounds("empty").height)
        assertEquals(36.dp, bounds("single").height)
        assertEquals(256.dp, bounds("bare").width)
        onNodeWithTag("Inbox").focusFromKeyboard()
        onNodeWithTag("Inbox").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionUp)
            pressKey(Key.MoveEnd)
        }
        onNodeWithTag("Inbox").assertIsFocused()
    }

    @Test
    fun rightToLeftPutsIconsAtTheRight() = runComposeUiTest {
        setSidebar(direction = LayoutDirection.Rtl) { Mail() }
        assertEquals(700.dp, bounds("sidebar").right)
        assertEquals((700 - 16).dp, bounds("Drafts-icon").right)
        assertTrue(bounds("badge").left < bounds("Inbox-icon").left)
        // The line is at the inner edge.
        assertTrue(onNodeWithTag("sidebar").drawnColors()[300][0].isCloseTo(light.border))
    }

    @Test
    fun insetsAreKeptClearOnceAndTheBackgroundReachesBehindThem() = runComposeUiTest {
        val insets = WindowInsets(left = 40.dp, top = 24.dp, bottom = 16.dp)
        setSidebar(systemBars = true) {
            KuiSidebar(Modifier.testTag("outer"), windowInsets = insets, footer = {
                KuiSidebarItem("User", Modifier.testTag("user")) { Box(Modifier.size(20.dp)) }
            }) {
                KuiSidebarItem("Item", Modifier.testTag("item")) { Box(Modifier.size(20.dp)) }
            }
            Box(Modifier.consumeWindowInsets(insets)) {
                KuiSidebar(Modifier.testTag("inner"), windowInsets = insets) { }
            }
        }
        onNodeWithTag("outer").assertWidthIsEqualTo((40 + 256).dp)
        onNodeWithTag("inner").assertWidthIsEqualTo(256.dp)
        assertEquals(40.dp, bounds("item").left)
        assertTrue(bounds("item").top >= 24.dp)
        assertEquals((600 - 16 - 8).dp, bounds("user").bottom)
        val behind = onNodeWithTag("outer").drawnColors()[5][5]
        assertTrue(abs(behind.red - 0.977f) < 0.01f, "background behind the status bar is $behind")
    }

    @Test
    fun toggleReportsTheNewStateAndHasAName() = runComposeUiTest {
        var collapsed by mutableStateOf(false)
        setSidebar { KuiSidebarToggle(collapsed, { collapsed = it }) }
        onNodeWithContentDescription("Collapse sidebar").performClick()
        assertEquals(true, collapsed)
        onNodeWithContentDescription("Expand sidebar").focusFromKeyboard()
        press(Key.Spacebar)
        assertEquals(false, collapsed)
    }
}
