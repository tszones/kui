package dev.kui.components.pagination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiPaginationTest {

    private fun ComposeUiTest.setPage(
        width: Dp = 700.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        sizes: KuiControlSizes = KuiControlSizes.Default,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0), controlSizes = sizes) {
                Box(Modifier.background(Color.White).padding(8.dp).requiredWidth(width)) { content() }
            }
        }
    }

    /** With the numbers that people see. */
    @Composable
    private fun Pages(number: Int, count: Int, onChange: (Int) -> Unit) = KuiPagination(number - 1, count, { onChange(it + 1) })

    private fun ComposeUiTest.isPlaced(description: String) =
        onNodeWithContentDescription(description).fetchSemanticsNode().layoutInfo.isPlaced

    private fun ComposeUiTest.bounds(description: String) = onNodeWithContentDescription(description).getUnclippedBoundsInRoot()

    private fun ComposeUiTest.press(key: Key) = onNode(isFocused()).performKeyInput { pressKey(key) }

    @Test
    fun thePagesAroundTheCurrentOneAreShown() {
        assertEquals(listOf(1), pagesToShow(1, 1, 1))
        assertEquals((1..7).toList(), pagesToShow(4, 7, 1))
        assertEquals(listOf(1, 2, 3, 4, 5, 0, 20), pagesToShow(1, 20, 1))
        assertEquals(listOf(1, 2, 3, 4, 5, 0, 20), pagesToShow(4, 20, 1))
        assertEquals(listOf(1, 0, 4, 5, 6, -1, 20), pagesToShow(5, 20, 1))
        assertEquals(listOf(1, 0, 15, 16, 17, -1, 20), pagesToShow(16, 20, 1))
        assertEquals(listOf(1, 0, 16, 17, 18, 19, 20), pagesToShow(17, 20, 1))
        assertEquals(listOf(1, 0, 16, 17, 18, 19, 20), pagesToShow(20, 20, 1))
        assertEquals(listOf(1, 0, 10, -1, 20), pagesToShow(10, 20, 0))
    }

    @Test
    fun thereAreAlwaysAsManyPlacesAndNoGapOfOnePage() {
        for (siblings in 0..3) for (count in 1..30) for (current in 1..count) {
            val shown = pagesToShow(current, count, siblings)
            val note = "$current of $count with $siblings: $shown"
            assertEquals(minOf(count, siblings * 2 + 5), shown.size, note)
            assertEquals(shown.size, shown.distinct().size, note)
            assertTrue((maxOf(1, current - siblings)..minOf(count, current + siblings)).all { it in shown }, note)
            shown.windowed(3).filter { it[1] < 1 }.forEach { (before, _, after) -> assertTrue(after - before > 2, note) }
            shown.filter { it > 0 }.let { assertEquals(it.sorted(), it, note) }
        }
    }

    @Test
    fun clicksGoToAPageBackAndForward() = runComposeUiTest {
        var page by mutableIntStateOf(1)
        val calls = mutableListOf<Int>()
        setPage { Pages(page, 20, { page = it; calls += it }) }
        onNodeWithContentDescription("Previous").assertIsNotEnabled().performClick()
        onNodeWithContentDescription("Page 1").assertIsSelected().performClick()
        assertEquals(emptyList(), calls)
        onNodeWithContentDescription("Next").performClick()
        onNodeWithContentDescription("Page 5").performClick()
        onNodeWithContentDescription("Page 5").assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        onNodeWithContentDescription("Previous").assertIsEnabled().performClick()
        onNodeWithContentDescription("Page 20").performClick()
        onNodeWithContentDescription("Next").assertIsNotEnabled().performClick()
        assertEquals(listOf(2, 5, 4, 20), calls)
    }

    @Test
    fun theButtonsStayWhereTheyAre() = runComposeUiTest {
        var page by mutableIntStateOf(1)
        setPage { Pages(page, 120, { page = it }) }
        val next = bounds("Next")
        val last = bounds("Page 120")
        repeat(119) {
            onNodeWithContentDescription("Next").performClick()
            if (it in listOf(3, 9, 50, 98, 99, 118)) {
                waitForIdle()
                assertEquals(next, bounds("Next"), "page $page")
                assertEquals(last, bounds("Page 120"), "page $page")
            }
        }
        assertEquals(120, page)
    }

    @Test
    fun focusStaysOnThePageAndOnTheButtonThatWasPressed() = runComposeUiTest {
        var page by mutableIntStateOf(1)
        setPage { Pages(page, 20, { page = it }) }
        onNodeWithContentDescription("Page 5").focusFromKeyboard()
        press(Key.Enter)
        waitForIdle()
        assertEquals(5, page)
        onNodeWithContentDescription("Page 5").assertIsFocused()
        press(Key.Tab)
        onNodeWithContentDescription("Page 6").assertIsFocused()

        page = 19
        waitForIdle()
        onNodeWithContentDescription("Next").focusFromKeyboard()
        press(Key.Spacebar)
        waitForIdle()
        assertEquals(20, page)
        onNodeWithContentDescription("Next").assertIsNotEnabled().assertIsFocused()
        press(Key.Enter)
        assertEquals(20, page)
    }

    @Test
    fun tabSkipsAButtonThatLeadsNowhere() = runComposeUiTest {
        setPage { Pages(1, 3, {}) }
        onNodeWithContentDescription("Page 1").focusFromKeyboard()
        press(Key.Tab)
        onNodeWithContentDescription("Page 2").assertIsFocused()
        press(Key.Tab)
        press(Key.Tab)
        onNodeWithContentDescription("Next").assertIsFocused()
    }

    @Test
    fun aNarrowSpaceShowsWhereOneIsInsteadOfTheNumbers() = runComposeUiTest {
        var width by mutableStateOf(700.dp)
        var page by mutableIntStateOf(3)
        setContent {
            TestWindow {
                KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                    Box(Modifier.requiredWidth(width).testTag("space")) { Pages(page, 20, { page = it }) }
                }
            }
        }
        assertTrue(isPlaced("Page 3"))
        width = 320.dp
        waitForIdle()
        assertTrue(!isPlaced("Page 3"))
        assertTrue(onNodeWithText("Page 3 of 20").fetchSemanticsNode().layoutInfo.isPlaced)
        val wide = bounds("Previous").width
        assertTrue(wide > 60.dp, "has its label at $wide")
        assertEquals(0.dp, bounds("Previous").left)
        assertEquals(320.dp, bounds("Next").right)
        onNodeWithContentDescription("Next").performClick()
        onNodeWithText("Page 4 of 20").assertExists()

        width = 180.dp
        waitForIdle()
        assertEquals(36.dp, bounds("Previous").width)
        assertEquals(180.dp, bounds("Next").right)
        val text = onNodeWithText("Page 4 of 20").getUnclippedBoundsInRoot()
        assertTrue(text.left >= bounds("Previous").right && text.right <= bounds("Next").left)
    }

    @Test
    fun largeTextOnASmallPhoneFits() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            setPage(width = 288.dp, fontScale = 2f, direction = direction) { Pages(3, 20, {}) }
            val (first, last) = if (direction == LayoutDirection.Ltr) "Previous" to "Next" else "Next" to "Previous"
            val text = onNodeWithText("Page 3 of 20").getUnclippedBoundsInRoot()
            assertTrue(text.left >= bounds(first).right && text.right <= bounds(last).left, "$direction $text")
        }
    }

    @Test
    fun buttonsAreLargeEnoughForAFinger() = runComposeUiTest {
        setPage(sizes = KuiControlSizes.Touch) { Pages(3, 20, {}) }
        for (name in listOf("Previous", "Page 1", "Next")) {
            assertTrue(bounds(name).width >= 40.dp && bounds(name).height >= 40.dp, name)
        }
    }

    @Test
    fun theCallerCountsFromZero() = runComposeUiTest {
        var page by mutableIntStateOf(0)
        setPage { KuiPagination(page, 20, { page = it }) }
        onNodeWithContentDescription("Page 1").assertIsSelected()
        onNodeWithContentDescription("Next").performClick()
        assertEquals(1, page)
        onNodeWithContentDescription("Page 20").performClick()
        assertEquals(19, page)
        onNodeWithContentDescription("Page 20").assertIsSelected()
        onNodeWithContentDescription("Previous").performClick()
        assertEquals(18, page)
    }

    @Test
    fun pagesThatDoNotExistAndNoPagesAtAllWork() = runComposeUiTest {
        var page by mutableIntStateOf(9)
        var count by mutableIntStateOf(3)
        setPage { KuiPagination(page, count, { page = it }) }
        onNodeWithContentDescription("Page 3").assertIsSelected()
        onNodeWithContentDescription("Next").assertIsNotEnabled()
        onNodeWithContentDescription("Previous").performClick()
        assertEquals(1, page)
        page = -4
        waitForIdle()
        onNodeWithContentDescription("Page 1").assertIsSelected()
        count = 0
        waitForIdle()
        onNodeWithContentDescription("Next").assertIsNotEnabled()
        onNodeWithContentDescription("Previous").assertIsNotEnabled()
        onNodeWithContentDescription("Page 1").assertIsSelected()
    }
}
