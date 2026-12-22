package dev.kui.components.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.kui.TestBack
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiSheetTest {

    private val still = KuiMotion(fastMillis = 0, baseMillis = 0)
    private val back = TestBack()
    private var open by mutableStateOf(false)
    private var requests = 0

    private fun ComposeUiTest.setPage(
        side: KuiSheetSide = KuiSheetSide.End,
        motion: KuiMotion = still,
        direction: LayoutDirection = LayoutDirection.Ltr,
        dark: Boolean = false,
        fontScale: Float = 1f,
        dismissOnBackPress: Boolean = true,
        dismissOnClickOutside: Boolean = true,
        content: @Composable () -> Unit = {},
    ) = setContent {
        val colors = if (dark) neutralDarkColors() else neutralLightColors()
        back.Provide {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalLayoutDirection provides direction,
            ) {
                KuiTheme(colors = colors, motion = motion) {
                    Box(Modifier.fillMaxSize().background(colors.background)) {
                        KuiButton({ open = true }, Modifier.testTag("trigger")) { KuiButtonText("Open") }
                        KuiSheet(
                            open = open,
                            onDismissRequest = {
                                requests += 1
                                open = false
                            },
                            modifier = Modifier.testTag("sheet"),
                            side = side,
                            dismissOnBackPress = dismissOnBackPress,
                            dismissOnClickOutside = dismissOnClickOutside,
                        ) {
                            KuiSheetHeader(Modifier.testTag("header")) {
                                KuiSheetTitle("Filters")
                                KuiSheetDescription("48 projects match.")
                            }
                            content()
                            KuiSheetFooter(Modifier.testTag("footer")) {
                                KuiButton({}, Modifier.testTag("first")) { KuiButtonText("Reset") }
                                KuiButton({ open = false }, Modifier.testTag("last")) { KuiButtonText("Apply") }
                            }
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

    private fun ComposeUiTest.press(key: Key) {
        onNode(isPopup()).performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun assertClose(expected: Float, actual: Float, message: String) =
        assertTrue(abs(expected - actual) <= 1f, "$message: $actual, not $expected")

    @Test
    fun sitsAtItsEdge() {
        for (direction in LayoutDirection.entries) for (side in KuiSheetSide.entries - KuiSheetSide.Auto) runComposeUiTest {
            open = false
            setPage(side, direction = direction)
            show()
            val window = onNode(isPopup()).getUnclippedBoundsInRoot()
            val sheet = bounds("sheet")
            val name = "$side $direction"
            val atLeft = (side == KuiSheetSide.Start) == (direction == LayoutDirection.Ltr)
            when (side) {
                KuiSheetSide.Start, KuiSheetSide.End -> {
                    assertClose(window.top.value, sheet.top.value, "$name top")
                    assertClose(window.bottom.value, sheet.bottom.value, "$name bottom")
                    if (atLeft) {
                        assertClose(window.left.value, sheet.left.value, "$name left")
                    } else {
                        assertClose(window.right.value, sheet.right.value, "$name right")
                    }
                    val expected = minOf(384.dp, window.right - window.left - 56.dp)
                    assertClose(expected.value, (sheet.right - sheet.left).value, "$name width")
                }
                else -> {
                    assertClose(window.left.value, sheet.left.value, "$name left")
                    assertClose(window.right.value, sheet.right.value, "$name right")
                    if (side == KuiSheetSide.Top) {
                        assertClose(window.top.value, sheet.top.value, "$name top")
                    } else {
                        assertClose(window.bottom.value, sheet.bottom.value, "$name bottom")
                    }
                }
            }
        }
    }

    /** On Android the sheet is in a window of its own, so both are measured on the screen. */
    @Test
    fun keepsClearOfTheSystemBars() = runComposeUiTest {
        var page = Rect.Zero
        var header = Rect.Zero
        var footer = Rect.Zero
        fun LayoutCoordinates.onScreen() = Rect(positionOnScreen(), size.toSize())
        setContent {
            KuiTheme(motion = still) {
                val insets = WindowInsets.safeDrawing
                val density = LocalDensity.current
                Box(
                    Modifier.fillMaxSize().onGloballyPositioned {
                        val root = it.findRootCoordinates().onScreen()
                        page = Rect(root.left, root.top + insets.getTop(density), root.right, root.bottom - insets.getBottom(density))
                    },
                )
                KuiSheet(open = true, onDismissRequest = {}, side = KuiSheetSide.End) {
                    KuiSheetHeader(Modifier.onGloballyPositioned { header = it.onScreen() }) { KuiSheetTitle("Filters") }
                    KuiSheetFooter(Modifier.onGloballyPositioned { footer = it.onScreen() }) { KuiButton({}) { KuiButtonText("Apply") } }
                }
            }
        }
        waitForIdle()
        assertTrue(header.height > 0 && footer.height > 0, "nothing was measured")
        assertTrue(header.top > page.top, "the header at ${header.top} is under what ends at ${page.top}")
        assertTrue(footer.bottom < page.bottom, "the footer at ${footer.bottom} is under what begins at ${page.bottom}")
    }

    @Test
    fun theFooterOfAHighSheetIsAtTheBottom() = runComposeUiTest {
        setPage()
        show()
        val sheet = bounds("sheet")
        val space = (sheet.bottom - bounds("footer").bottom).value
        // The system bars of a phone add to the padding.
        assertTrue(space in 23.5f..100f, "$space below the footer")
        assertTrue((bounds("footer").top - bounds("header").bottom).value > 100f)
    }

    @Test
    fun longContentScrollsBetweenHeaderAndFooter() {
        for (side in listOf(KuiSheetSide.End, KuiSheetSide.Bottom, KuiSheetSide.Top)) runComposeUiTest {
            open = false
            setPage(side) {
                KuiSheetContent { repeat(40) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) } }
            }
            show()
            val header = bounds("header")
            val footer = bounds("footer")
            onNodeWithTag("row39").performScrollTo().assertIsDisplayed()
            assertEquals(header, bounds("header"))
            assertEquals(footer, bounds("footer"))
            onNodeWithTag("header").assertIsDisplayed()
            onNodeWithTag("last").assertIsDisplayed()
            if (side != KuiSheetSide.End) {
                val window = onNode(isPopup()).getUnclippedBoundsInRoot()
                val sheet = bounds("sheet")
                assertTrue((window.bottom - window.top - (sheet.bottom - sheet.top)).value >= 55f, "$side covers the page")
            }
        }
    }

    @Test
    fun aLazyListCanBeTheContent() = runComposeUiTest {
        setPage {
            KuiSheetContent(scrollable = false) {
                LazyColumn(Modifier.testTag("list")) {
                    items(1000) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
                }
            }
        }
        show()
        onNodeWithTag("list").performScrollToIndex(999)
        onNodeWithTag("row999").assertIsDisplayed()
        onNodeWithTag("last").assertIsDisplayed()
    }

    @Test
    fun escapeAndAClickOutsideClose() = runComposeUiTest {
        setPage()
        show()
        back.press(this)
        onNodeWithTag("sheet").assertDoesNotExist()
        show()
        onNodeWithTag("sheet").performMouseInput { click(Offset(6f, 6f)) }
        onNodeWithTag("sheet").assertIsDisplayed()
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        onNodeWithTag("sheet").assertDoesNotExist()
        assertEquals(2, requests)
    }

    @Test
    fun bothCanBeTurnedOff() = runComposeUiTest {
        setPage(dismissOnBackPress = false, dismissOnClickOutside = false)
        show()
        back.press(this)
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        onNodeWithTag("sheet").assertIsDisplayed()
        assertEquals(0, requests)
    }

    @Test
    fun focusEntersStaysInsideAndReturns() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").focusFromKeyboard()
        onNodeWithTag("trigger").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithTag("sheet").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("first").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("last").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("first").assertIsFocused()
        back.press(this)
        onNodeWithTag("trigger").assertIsFocused()
    }

    @Test
    fun isADialogNamedByItsTitle() = runComposeUiTest {
        setPage()
        show()
        onNodeWithTag("sheet")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Filters"))
            .assertContentDescriptionEquals("Filters\n48 projects match.")
    }

    @Test
    fun theActionsCanBeReachedAt200Percent() {
        for (side in listOf(KuiSheetSide.End, KuiSheetSide.Bottom)) runComposeUiTest {
            open = false
            setPage(side, fontScale = 2f)
            show()
            for (tag in listOf("header", "first", "last")) onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun drawsItsSurfaceAndBorderFromTheTheme() {
        for (dark in listOf(false, true)) runComposeUiTest {
            open = false
            setPage(dark = dark)
            show()
            val colors = if (dark) neutralDarkColors() else neutralLightColors()
            val row = onNodeWithTag("sheet").drawnColors().let { it[it.size / 2] }
            assertTrue(row[0].isCloseTo(colors.border), "border is ${row[0]}")
            assertTrue(row[8].isCloseTo(colors.card), "surface is ${row[8]}")
        }
    }

    @Test
    fun slidesInAndOutWithoutAJump() {
        for (side in KuiSheetSide.entries - KuiSheetSide.Auto) runComposeUiTest {
            open = false
            mainClock.autoAdvance = false
            setPage(side, motion = KuiMotion(fastMillis = 100, baseMillis = 100))
            mainClock.advanceTimeByFrame()

            /** How much of the sheet is inside the window, from 0 to 1. */
            fun shown(): Float {
                val window = onNode(isPopup()).getUnclippedBoundsInRoot()
                val sheet = bounds("sheet")
                return when (side) {
                    KuiSheetSide.Start -> (sheet.right - window.left) / (sheet.right - sheet.left)
                    KuiSheetSide.End -> (window.right - sheet.left) / (sheet.right - sheet.left)
                    KuiSheetSide.Top -> (sheet.bottom - window.top) / (sheet.bottom - sheet.top)
                    else -> (window.bottom - sheet.top) / (sheet.bottom - sheet.top)
                }
            }
            open = true
            mainClock.advanceTimeByFrame()
            val opening = List(20) { shown().also { mainClock.advanceTimeByFrame() } }
            assertTrue(abs(opening.first()) < 0.01f, "$side starts at $opening")
            assertTrue(opening.zipWithNext().all { (a, b) -> b >= a - 0.001f }, "$side is not steady: $opening")
            assertTrue(opening.any { it in 0.1f..0.9f } && abs(opening.last() - 1f) < 0.01f, "$side: $opening")

            open = false
            val closing = buildList {
                repeat(20) {
                    if (onAllSheets() > 0) add(shown())
                    mainClock.advanceTimeByFrame()
                }
            }
            assertTrue(closing.zipWithNext().all { (a, b) -> b <= a + 0.001f }, "$side is not steady: $closing")
            assertTrue(closing.last() < 0.1f, "$side: $closing")
            onNodeWithTag("sheet").assertDoesNotExist()
        }
    }

    @Test
    fun growsAndShrinksWithItsContentWithoutAJump() = runComposeUiTest {
        var rows by mutableStateOf(2)
        setPage(KuiSheetSide.Bottom, motion = KuiMotion.Default) {
            KuiSheetContent {
                repeat(rows) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
            }
        }
        show()
        fun height() = bounds("sheet").let { (it.bottom - it.top).value }
        for (count in listOf(5, 1)) {
            val before = height()
            mainClock.autoAdvance = false
            rows = count
            val steps = List(40) { height().also { mainClock.advanceTimeByFrame() } }
            mainClock.autoAdvance = true
            waitForIdle()
            val after = height()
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

    private fun ComposeUiTest.onAllSheets(): Int =
        onAllNodes(hasTestTag("sheet")).fetchSemanticsNodes().size

    @Test
    fun zeroMotionOpensAndClosesAtOnce() = runComposeUiTest {
        setPage()
        mainClock.autoAdvance = false
        open = true
        repeat(3) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("sheet").assertIsDisplayed()
        open = false
        repeat(3) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("sheet").assertDoesNotExist()
    }
}
