package dev.kui.components.topbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import dev.kui.TestWindow
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiTopBarTest {

    private val light = KuiThemeDefaults.lightColors

    private fun ComposeUiTest.setBar(
        width: Dp = 360.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        systemBars: Boolean = false,
        controlSizes: KuiControlSizes = KuiControlSizes.Default,
        motion: KuiMotion = KuiMotion(0, 0),
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction, systemBars) {
            KuiTheme(KuiAppearance.Light, controlSizes = controlSizes, motion = motion) {
                Column(Modifier.requiredWidth(width).background(Color.White)) { content() }
            }
        }
    }

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    @Test
    fun titleIsAHeadingAndTheBackButtonHasAName() = runComposeUiTest {
        var backs = 0
        setBar {
            KuiTopBar(leading = { KuiTopBarBackButton(onClick = { backs++ }, contentDescription = "Go back") }) {
                KuiTopBarTitle("Inbox")
            }
        }
        onNodeWithText("Inbox").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithContentDescription("Go back").performClick().focusFromKeyboard()
        onNodeWithContentDescription("Go back").performKeyInput { pressKey(Key.Enter) }
        assertEquals(2, backs)
    }

    @Test
    fun tabMovesFromTheBackButtonToTheActions() = runComposeUiTest {
        setBar {
            KuiTopBar(
                leading = { KuiTopBarBackButton(onClick = {}) },
                trailing = {
                    KuiButton(onClick = {}) { KuiButtonText("One") }
                    KuiButton(onClick = {}) { KuiButtonText("Two") }
                },
            ) { KuiTopBarTitle("Title") }
        }
        onNodeWithContentDescription("Back").focusFromKeyboard()
        for (next in listOf("One", "Two")) {
            onNode(isFocused()).performKeyInput { pressKey(Key.Tab) }
            onNodeWithText(next).assertIsFocused()
        }
    }

    @Test
    fun barIsTallEnoughForAFingerAndGrowsWithTheFont() {
        for ((sizes, scale, height) in listOf(
            Triple(KuiControlSizes.Default, 1f, 56.dp),
            Triple(KuiControlSizes.Touch, 1f, 60.dp),
        )) runComposeUiTest {
            setBar(controlSizes = sizes, fontScale = scale) {
                KuiTopBar(Modifier.testTag("bar")) { KuiTopBarTitle("Title") }
            }
            onNodeWithTag("bar").assertHeightIsEqualTo(height)
        }
        runComposeUiTest {
            setBar(fontScale = 2f) {
                KuiTopBar(Modifier.testTag("bar")) {
                    KuiTopBarTitle("Title", Modifier.testTag("title"))
                    KuiTopBarTitle("Second line", Modifier.testTag("second"))
                }
            }
            val bar = bounds("bar")
            // Android enlarges large text less than small text, so this is not twice the 18sp.
            assertTrue(bounds("title").height > 30.dp, "the title is ${bounds("title").height}")
            assertTrue(bounds("title").top >= bar.top + 4.dp)
            assertTrue(bounds("second").bottom <= bar.bottom - 4.dp)
        }
    }

    @Test
    fun aLongTitleLeavesRoomForTheButtons() = runComposeUiTest {
        setBar(width = 320.dp, fontScale = 2f, controlSizes = KuiControlSizes.Touch) {
            KuiTopBar(
                modifier = Modifier.testTag("bar"),
                leading = { KuiTopBarBackButton(onClick = {}, Modifier.testTag("back")) },
                trailing = {
                    Box(Modifier.testTag("first").size(40.dp))
                    Box(Modifier.testTag("last").size(40.dp))
                },
            ) { KuiTopBarTitle("A very long title that does not fit", Modifier.testTag("title")) }
        }
        assertEquals(8.dp, bounds("back").left)
        assertEquals(40.dp, bounds("back").run { right - left })
        assertEquals(312.dp, bounds("last").right)
        assertTrue(bounds("title").left >= bounds("back").right)
        assertTrue(bounds("title").right <= bounds("first").left - 8.dp)
        assertTrue(bounds("title").height < 60.dp, "the title wraps")
    }

    @Test
    fun aBarWithoutATitleKeepsItsHeight() = runComposeUiTest {
        setBar(width = 320.dp) {
            KuiTopBar(Modifier.testTag("empty")) { }
            KuiTopBar(Modifier.testTag("blank")) { KuiTopBarTitle("") }
        }
        assertEquals(56.dp, bounds("empty").height)
        assertEquals(56.dp, bounds("blank").height)
    }

    @Test
    fun aBarWithoutButtonsLinesUpWithThePage() = runComposeUiTest {
        setBar { KuiTopBar { KuiTopBarTitle("Title", Modifier.testTag("title")) } }
        assertEquals(16.dp, bounds("title").left)
    }

    @Test
    fun lineFollowsTheScrollStateWithoutMovingAnything() = runComposeUiTest {
        setBar {
            val list = rememberLazyListState()
            KuiTopBar(Modifier.testTag("bar"), scrolled = list.canScrollBackward) { KuiTopBarTitle("Title") }
            LazyColumn(Modifier.testTag("list").height(200.dp), list) {
                items(100) { Box(Modifier.size(100.dp)) }
            }
        }
        fun hasLine() = onNodeWithTag("bar").drawnColors().last()[180].isCloseTo(light.border)
        val height = bounds("bar").height
        assertFalse(hasLine())
        onNodeWithTag("list").performScrollToIndex(5)
        assertTrue(hasLine())
        assertEquals(height, bounds("bar").height)
        onNodeWithTag("list").performScrollToIndex(0)
        assertFalse(hasLine())
    }

    @Test
    fun insetsAreKeptClearOnceAndTheBackgroundReachesBehindThem() = runComposeUiTest {
        val insets = WindowInsets(left = 30.dp, top = 40.dp)
        setBar(systemBars = true) {
            KuiTopBar(Modifier.testTag("bar"), windowInsets = insets) {
                KuiTopBarTitle("Title", Modifier.testTag("title"))
            }
            Box(Modifier.consumeWindowInsets(insets)) {
                KuiTopBar(Modifier.testTag("inner"), windowInsets = insets) {
                    KuiTopBarTitle("Title", Modifier.testTag("inner-title"))
                }
            }
        }
        onNodeWithTag("bar").assertHeightIsEqualTo((40 + 56).dp)
        assertEquals((30 + 16).dp, bounds("title").left)
        assertTrue(bounds("title").top >= 40.dp)
        assertTrue(onNodeWithTag("bar").drawnColors()[5][5].isCloseTo(light.background))
        onNodeWithTag("inner").assertHeightIsEqualTo(56.dp)
        assertEquals(16.dp, bounds("inner-title").left)
    }

    @Test
    fun rightToLeftMirrorsTheBarAndTheArrow() {
        val arrows = LayoutDirection.entries.associateWith { direction ->
            lateinit var pixels: List<List<Color>>
            runComposeUiTest {
                setBar(direction = direction) {
                    KuiTopBar(leading = { KuiTopBarBackButton(onClick = {}, Modifier.testTag("back")) }) {
                        KuiTopBarTitle("Title", Modifier.testTag("title"))
                    }
                }
                if (direction == LayoutDirection.Rtl) assertEquals(352.dp, bounds("back").right)
                pixels = onNodeWithTag("back").drawnColors()
            }
            pixels
        }
        // The head of the arrow has ink above the shaft; the 20dp icon starts at 8dp.
        fun List<List<Color>>.ink(columns: IntRange) = (8..15).sumOf { y -> columns.count { x -> this[y][x].red < 0.5f } }
        val left = 11..17
        val right = 18..24
        arrows.getValue(LayoutDirection.Ltr).let { assertTrue(it.ink(left) > 0 && it.ink(right) == 0) }
        arrows.getValue(LayoutDirection.Rtl).let { assertTrue(it.ink(left) == 0 && it.ink(right) > 0) }
    }
}
