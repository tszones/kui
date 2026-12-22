package dev.kui.components.tabbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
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
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.components.badge.KuiCountBadge
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.LocalKuiContentColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiTabBarTest {

    private val light = KuiThemeDefaults.lightColors
    private val pages = listOf("Home", "Search", "Inbox", "Settings")

    private fun ComposeUiTest.setBar(
        width: Dp = 360.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        systemBars: Boolean = false,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction, systemBars) {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                Column(Modifier.requiredWidth(width).background(Color.White)) { content() }
            }
        }
    }

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.layoutOf(label: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.single()
    }

    private fun ComposeUiTest.fontSize(label: String): Float {
        val result = layoutOf(label)
        assertFalse(result.isLineEllipsized(0), "$label is cut off")
        return result.layoutInput.style.fontSize.value
    }

    @Composable
    private fun Tabs(selected: String, onSelect: (String) -> Unit = {}, disabled: String? = null, names: List<String> = pages) {
        KuiTabBar(Modifier.testTag("bar")) {
            for (page in names) {
                KuiTabBarItem(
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

    @Test
    fun tabsAreReadWithTheirNameBadgeStateAndPosition() = runComposeUiTest {
        var page by mutableStateOf("Home")
        setBar { Tabs(page, { page = it }) }
        // Compose derives "1 of 4" from the group and the selected state of its members.
        onNodeWithTag("bar").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
        onNodeWithTag("Home")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertTextEquals("Home")
            .assertIsSelected()
        onNodeWithTag("Inbox")
            .assertTextEquals("Inbox")
            .assertContentDescriptionEquals("3 unread")
            .assertIsNotSelected()
            .performClick()
        onNodeWithTag("Inbox").assertIsSelected()
        onNodeWithTag("Home").assertIsNotSelected()
    }

    @Test
    fun arrowKeysAndTabMoveFocusAndSkipDisabledTabs() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            var page by mutableStateOf("Home")
            setBar(direction = direction) { Tabs(page, { page = it }, disabled = "Search") }
            val forward = if (direction == LayoutDirection.Ltr) Key.DirectionRight else Key.DirectionLeft
            val back = if (direction == LayoutDirection.Ltr) Key.DirectionLeft else Key.DirectionRight
            fun press(key: Key) = onNode(isFocused()).performKeyInput { pressKey(key) }

            onNodeWithTag("Search").assertIsNotEnabled()
            onNodeWithTag("Home").focusFromKeyboard()
            press(forward)
            onNodeWithTag("Inbox").assertIsFocused()
            assertEquals("Home", page, "focus alone does not change the page")
            press(Key.Enter)
            assertEquals("Inbox", page)
            press(forward)
            press(forward)
            onNodeWithTag("Settings").assertIsFocused()
            press(back)
            onNodeWithTag("Inbox").assertIsFocused()
            press(Key.Tab)
            onNodeWithTag("Settings").assertIsFocused()
            press(Key.Spacebar)
            assertEquals("Settings", page)
        }
    }

    @Test
    fun selectedTabAndItsIconUseTheForegroundColor() = runComposeUiTest {
        setBar { Tabs("Home") }
        fun icon(page: String) = onNodeWithTag("$page-icon", useUnmergedTree = true).drawnColors()[10][5]
        assertTrue(icon("Home").isCloseTo(light.foreground))
        assertTrue(icon("Search").isCloseTo(light.mutedForeground))
    }

    @Test
    fun focusRingIsVisible() = runComposeUiTest {
        setBar { Tabs("Home") }
        fun edge() = onNodeWithTag("Search").drawnColors().let { it[it.size / 2][1] }
        assertTrue(edge().isCloseTo(light.background))
        onNodeWithTag("Search").focusFromKeyboard()
        waitForIdle()
        assertTrue(edge().isCloseTo(light.ring))
    }

    @Test
    fun aMouseClickShowsNoFocusRing() = runComposeUiTest {
        setBar { Tabs("Home") }
        onNodeWithTag("Search").performMouseInput { click(); moveTo(Offset(-20f, -20f)) }
        waitForIdle()
        val edge = onNodeWithTag("Search").drawnColors().let { it[it.size / 2][1] }
        assertTrue(edge.isCloseTo(light.background), "a click shows $edge")
    }

    @Test
    fun tabsShareTheWidthAndAreLargeEnoughForAFinger() {
        for (names in listOf(pages.take(3), pages, pages + "Profile")) runComposeUiTest {
            setBar(width = 320.dp) { Tabs("Home", names = names) }
            val width = 312f / names.size
            for (page in names) {
                val tab = bounds(page)
                assertTrue(tab.width.value in width - 1f..width + 1f, "$page is ${tab.width} wide instead of $width")
                assertTrue(tab.height >= 48.dp)
            }
        }
    }

    @Test
    fun labelsHaveOneSizeThatFitsTheLongestOne() {
        // A label that is much longer than the others, so that it does not fit at the full size with any font.
        val names = listOf("Me", "Home", "Information")
        for ((scale, width) in listOf(2f to 300.dp, 1.5f to 220.dp)) runComposeUiTest {
            setBar(width = width, fontScale = scale) { Tabs("Home", names = names) }
            val sizes = names.map { fontSize(it) }
            assertEquals(1, sizes.distinct().size, "sizes at $scale: $sizes")
            assertTrue(sizes.first() < 12f && sizes.first() * scale >= 10f, "size at $scale: ${sizes.first()}")
            names.forEach { name ->
                val tab = bounds(name)
                val label = onNodeWithText(name, useUnmergedTree = true).getUnclippedBoundsInRoot()
                assertTrue(label.left >= tab.left && label.right <= tab.right && label.bottom <= tab.bottom)
            }
        }
    }

    @Test
    fun aLabelThatNeverFitsEndsInAnEllipsis() = runComposeUiTest {
        val names = listOf("Home", "Notifications and reminders", "Me")
        setBar(width = 240.dp, fontScale = 2f) { Tabs("Home", names = names) }
        val long = layoutOf(names[1])
        assertTrue(long.isLineEllipsized(0))
        assertEquals(10f, long.layoutInput.style.fontSize.value * 2f, 0.01f)
        assertEquals(long.layoutInput.style.fontSize.value, fontSize("Home"))
    }

    @Test
    fun largeTextMakesLabelsLargerWhereThereIsRoom() = runComposeUiTest {
        setBar(width = 360.dp, fontScale = 2f) { Tabs("Home", names = listOf("Home", "Me")) }
        assertEquals(12f, fontSize("Home"))
        assertTrue(onNodeWithText("Home", useUnmergedTree = true).getUnclippedBoundsInRoot().height > 24.dp)
    }

    @Test
    fun aNewLabelIsMeasuredInTheSameFrame() = runComposeUiTest {
        var last by mutableStateOf("Me")
        setBar(width = 300.dp, fontScale = 2f) { Tabs("Home", names = listOf("Home", "Work", last)) }
        val before = fontSize("Home")
        mainClock.autoAdvance = false
        last = "Information"
        mainClock.advanceTimeByFrame()
        val after = fontSize("Home")
        assertTrue(after < before, "$after is not smaller than $before")
        assertEquals(after, fontSize("Information"))
    }

    @Test
    fun badgeSitsAtTheOuterCornerOfTheIcon() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            setBar(direction = direction) { Tabs("Home") }
            val icon = bounds("Inbox-icon")
            val badge = bounds("badge")
            assertTrue(badge.top < icon.top + 4.dp && badge.bottom > icon.top)
            if (direction == LayoutDirection.Ltr) {
                assertTrue(badge.left > icon.left + 8.dp && badge.right > icon.right)
            } else {
                assertTrue(badge.right < icon.right - 8.dp && badge.left < icon.left)
            }
        }
    }

    @Test
    fun insetsAreKeptClearOnceAndTheBackgroundReachesBehindThem() = runComposeUiTest {
        val insets = WindowInsets(left = 40.dp, bottom = 24.dp)
        setBar(systemBars = true) {
            KuiTabBar(Modifier.testTag("bar"), insets) {
                KuiTabBarItem(true, {}, "Home", Modifier.testTag("Home")) { Box(Modifier.size(20.dp)) }
            }
            Box(Modifier.consumeWindowInsets(insets)) {
                KuiTabBar(Modifier.testTag("inner"), insets) {
                    KuiTabBarItem(true, {}, "Home", Modifier.testTag("inner-home")) { Box(Modifier.size(20.dp)) }
                }
            }
        }
        assertEquals(24.dp, bounds("bar").height - bounds("inner").height)
        assertEquals(44.dp, bounds("Home").left)
        assertEquals(4.dp, bounds("inner-home").left)
        assertEquals(28.dp, bounds("bar").bottom - bounds("Home").bottom)
        assertTrue(onNodeWithTag("bar").drawnColors().last()[5].isCloseTo(light.background))
        assertTrue(onNodeWithTag("bar").drawnColors().first()[5].isCloseTo(light.border))
    }
}
