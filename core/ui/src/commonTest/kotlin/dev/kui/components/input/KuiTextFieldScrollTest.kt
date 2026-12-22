package dev.kui.components.input

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import dev.kui.components.textarea.KuiTextarea
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A focused field is scrolled into view as a whole, not only its cursor. */
@OptIn(ExperimentalTestApi::class)
class KuiTextFieldScrollTest {

    /** Pixels in dp. Rounded, so comparisons allow 1dp. */
    private fun ComposeUiTest.dp(px: Int): Int = (px / density.density).roundToInt()

    /** A 200dp tall viewport with [content] between spacers. */
    private fun ComposeUiTest.scrolling(
        scroll: ScrollState,
        above: Int,
        viewport: () -> Int = { 200 },
        content: @Composable () -> Unit,
    ) = setContent {
        KuiTheme(appearance = KuiAppearance.Light) {
            Column(Modifier.size(300.dp, viewport().dp).testTag("viewport").verticalScroll(scroll)) {
                Spacer(Modifier.height(above.dp))
                content()
                Spacer(Modifier.height(600.dp))
            }
        }
    }

    private fun ComposeUiTest.assertWholeFieldVisible(tag: String = "field") {
        waitForIdle()
        val viewport = onNodeWithTag("viewport").fetchSemanticsNode().boundsInRoot
        val node = onNodeWithTag(tag).fetchSemanticsNode()
        val top = node.positionInRoot.y
        val bottom = top + node.size.height
        assertTrue(top >= viewport.top && bottom <= viewport.bottom, "field $top..$bottom in $viewport")
    }

    @Test
    fun tappingAPartlyHiddenFieldShowsAllOfIt() = runComposeUiTest {
        scrolling(ScrollState(0), above = 172) { KuiInput("Text", {}, Modifier.testTag("field")) }
        onNodeWithTag("field").performTouchInput { click(Offset(20f, 20f)) }
        assertWholeFieldVisible()
    }

    @Test
    fun focusingAHiddenFieldShowsAllOfIt() = runComposeUiTest {
        scrolling(ScrollState(0), above = 500) { KuiPasswordInput("Text", {}, Modifier.testTag("field")) }
        onNodeWithTag("field").requestFocus()
        assertWholeFieldVisible()
    }

    @Test
    fun aShrinkingViewportKeepsTheFocusedFieldVisible() = runComposeUiTest {
        var height by mutableStateOf(400)
        scrolling(ScrollState(0), above = 250, viewport = { height }) {
            KuiTextarea("One", {}, Modifier.testTag("field"))
        }
        onNodeWithTag("field").requestFocus()
        waitForIdle()
        // An on-screen keyboard opens over several frames.
        for (step in listOf(360, 320, 280, 240, 200)) {
            height = step
            mainClock.advanceTimeByFrame()
        }
        assertWholeFieldVisible()
    }

    @Test
    fun aGrowingTextareaKeepsItsLowerBorderVisible() = runComposeUiTest {
        val state = TextFieldState("One")
        scrolling(ScrollState(0), above = 100) { KuiTextarea(state, Modifier.testTag("field")) }
        repeat(4) { onNodeWithTag("field").performTextInput("\nMore") }
        assertWholeFieldVisible()
    }

    @Test
    fun aShrinkingViewportKeepsTheCursorOfATallFieldVisible() = runComposeUiTest {
        var height by mutableStateOf(800)
        val scroll = ScrollState(0)
        val state = TextFieldState(List(30) { "Line $it" }.joinToString("\n"), TextRange.Zero)
        scrolling(scroll, above = 50, viewport = { height }) {
            KuiTextarea(state, Modifier.testTag("field"))
        }
        onNodeWithTag("field").requestFocus()
        runOnIdle { state.edit { selection = TextRange(length) } }
        waitForIdle()
        height = 200
        waitForIdle()
        val lastLineBottom = 50 + dp(onNodeWithTag("field").fetchSemanticsNode().size.height) - 8
        val top = dp(scroll.value)
        assertTrue(lastLineBottom in top..top + 201, "cursor at $lastLineBottom, hidden at $top")
    }

    /** On a phone in landscape, about 70dp are left between a top bar and the keyboard. */
    @Test
    fun aSmallFieldThatDoesNotFitAboveTheKeyboardShowsItsCursor() = runComposeUiTest {
        var height by mutableStateOf(400)
        val scroll = ScrollState(0)
        val state = TextFieldState("One\nTwo\nThree\nFour\nFive", TextRange(13))
        scrolling(scroll, above = 150, viewport = { height }) { KuiTextarea(state, Modifier.testTag("field")) }
        fun assertLineVisible(line: Int) {
            waitForIdle()
            val lineHeight = (dp(onNodeWithTag("field").fetchSemanticsNode().size.height) - 16) / 5
            val top = 150 + 8 + lineHeight * line - dp(scroll.value)
            assertTrue(top >= -1 && top + lineHeight <= height + 1, "line $line at $top..${top + lineHeight} of $height")
        }
        onNodeWithTag("field").requestFocus()
        waitForIdle()
        for (step in listOf(320, 240, 160, 110, 70)) {
            height = step
            mainClock.advanceTimeByFrame()
        }
        assertLineVisible(2)
        for ((line, end) in listOf(4 to 23, 0 to 3)) {
            runOnIdle { state.edit { selection = TextRange(end) } }
            onNodeWithTag("field").performTextInput("!")
            assertLineVisible(line)
        }
    }

    @Test
    fun aFieldTallerThanTheViewportShowsItsCursor() = runComposeUiTest {
        val scroll = ScrollState(0)
        val state = TextFieldState(List(30) { "Line $it" }.joinToString("\n"), TextRange(0))
        scrolling(scroll, above = 50) { KuiTextarea(state, Modifier.testTag("field")) }
        onNodeWithTag("field").requestFocus()
        waitForIdle()
        assertTrue(dp(scroll.value) <= 60, "cursor on the first line, scrolled to ${dp(scroll.value)}")

        runOnIdle { state.edit { selection = TextRange(length) } }
        onNodeWithTag("field").performTextInput("!")
        waitForIdle()
        val lastLineBottom = 50 + dp(onNodeWithTag("field").fetchSemanticsNode().size.height) - 8
        assertTrue(lastLineBottom <= dp(scroll.value) + 201, "cursor at $lastLineBottom, below the viewport at ${dp(scroll.value)}")
        val settled = scroll.value
        onNodeWithTag("field").performTextInput("!")
        waitForIdle()
        assertEquals(settled, scroll.value, "typing on the same line must not scroll")
    }

    @Test
    fun aWideFieldDoesNotScrollSideways() = runComposeUiTest {
        val horizontal = ScrollState(0)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Box(Modifier.size(200.dp).testTag("viewport").horizontalScroll(horizontal)) {
                    KuiInput("Text", {}, Modifier.width(260.dp).testTag("field"))
                }
            }
        }
        onNodeWithTag("field").performTouchInput { click(Offset(20f, 20f)) }
        waitForIdle()
        assertEquals(0, horizontal.value)
    }
}
