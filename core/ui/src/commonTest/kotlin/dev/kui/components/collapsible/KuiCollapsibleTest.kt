package dev.kui.components.collapsible

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import dev.kui.TestWindow
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiCollapsibleTest {

    private fun ComposeUiTest.setPage(motion: KuiMotion = KuiMotion(), content: @Composable () -> Unit) = setContent {
        TestWindow {
            KuiTheme(KuiAppearance.Light, motion = motion) {
                Column(Modifier.requiredWidth(200.dp).background(Color.White).testTag("page")) { content() }
            }
        }
    }

    private fun ComposeUiTest.height(tag: String = "box") = onNodeWithTag(tag).getUnclippedBoundsInRoot().height.value.toInt()

    /** Goes on by [count] frames and returns the height in each of them. */
    private fun ComposeUiTest.frames(count: Int): List<Int> = List(count) {
        mainClock.advanceTimeByFrame()
        waitForIdle()
        height()
    }

    private fun assertSmooth(heights: List<Int>, note: String) {
        // 200dp in 180ms is 47 a frame at the steepest point of the curve.
        val largest = heights.zipWithNext { a, b -> abs(a - b) }.max()
        assertTrue(largest <= 48, "$note: a step of $largest in $heights")
    }

    @Test
    fun itStartsOpenOrClosedWithoutMoving() {
        for (open in listOf(true, false)) runComposeUiTest {
            mainClock.autoAdvance = false
            setPage { KuiCollapsible(open, Modifier.testTag("box")) { Box(Modifier.size(200.dp)) } }
            assertEquals(if (open) 200 else 0, height())
            assertEquals(setOf(if (open) 200 else 0), frames(5).toSet())
        }
    }

    @Test
    fun itOpensClosesAndTurnsRoundWithoutAJump() = runComposeUiTest {
        var open by mutableStateOf(false)
        setPage { KuiCollapsible(open, Modifier.testTag("box")) { Box(Modifier.size(200.dp)) } }
        waitForIdle()
        mainClock.autoAdvance = false
        val heights = mutableListOf(0)
        open = true
        heights += frames(6)
        assertTrue(heights.last() in 20..180, "$heights")
        open = false
        heights += frames(3)
        open = true
        heights += frames(20)
        assertEquals(200, heights.last())
        open = false
        heights += frames(5)
        open = true
        heights += frames(2)
        open = false
        heights += frames(20)
        assertEquals(0, heights.last())
        assertSmooth(heights, "turning round")
    }

    @Test
    fun itFollowsContentThatChangesOnTheWay() = runComposeUiTest {
        var open by mutableStateOf(false)
        var content by mutableStateOf(100.dp)
        setPage { KuiCollapsible(open, Modifier.testTag("box")) { Box(Modifier.width(20.dp).height(content)) } }
        waitForIdle()
        mainClock.autoAdvance = false
        val heights = mutableListOf(0)
        open = true
        heights += frames(6)
        content = 200.dp
        heights += frames(6)
        content = 120.dp
        heights += frames(20)
        assertEquals(120, heights.last())
        assertSmooth(heights, "content that changes")

        // At rest it is exactly as high as its content, in the same frame.
        content = 180.dp
        assertEquals(180, frames(1).single())
        content = 60.dp
        assertEquals(60, frames(1).single())
    }

    @Test
    fun theContentIsCutOffAndDoesNotMove() = runComposeUiTest {
        var open by mutableStateOf(false)
        setPage {
            KuiCollapsible(open, Modifier.testTag("box")) { Box(Modifier.testTag("content").size(200.dp).background(Color.Red)) }
            Box(Modifier.testTag("below").size(200.dp, 20.dp))
        }
        waitForIdle()
        mainClock.autoAdvance = false
        open = true
        frames(6)
        assertEquals(0.dp, onNodeWithTag("content").getUnclippedBoundsInRoot().top)
        assertEquals(height(), onNodeWithTag("below").getUnclippedBoundsInRoot().top.value.toInt())
        assertTrue(onNodeWithTag("below").drawnColors().flatten().none { it.isCloseTo(Color.Red) })
    }

    @Test
    fun nothingIsMovedOrFoundWhileItIsClosed() = runComposeUiTest {
        var open by mutableStateOf(true)
        setPage {
            Box(Modifier.testTag("before").size(10.dp).focusable())
            KuiCollapsible(open, Modifier.testTag("box")) {
                Box(Modifier.testTag("inside").size(10.dp).focusable()) { BasicText("Hidden") }
            }
            Box(Modifier.testTag("after").size(10.dp).focusable())
        }
        onNodeWithTag("before").focusFromKeyboard()
        onNodeWithTag("before").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("inside").assertIsFocused()
        open = false
        waitForIdle()
        onNodeWithText("Hidden").assertDoesNotExist()
        onNodeWithTag("before").focusFromKeyboard()
        onNodeWithTag("before").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("after").assertIsFocused()
    }

    @Test
    fun whatIsSavedComesBack() = runComposeUiTest {
        var open by mutableStateOf(true)
        setPage(KuiMotion(0, 0)) {
            KuiCollapsible(open) {
                var count by rememberSaveable { mutableIntStateOf(0) }
                KuiButton({ count++ }, Modifier.testTag("button")) { KuiButtonText("$count") }
            }
        }
        onNodeWithTag("button").performClick()
        open = false
        waitForIdle()
        onNodeWithTag("button").assertDoesNotExist()
        open = true
        onNodeWithText("1").assertExists()
    }

    @Test
    fun withoutMotionItIsThereAtOnce() = runComposeUiTest {
        var open by mutableStateOf(false)
        setPage(KuiMotion(0, 0)) { KuiCollapsible(open, Modifier.testTag("box")) { Box(Modifier.size(200.dp)) } }
        waitForIdle()
        mainClock.autoAdvance = false
        open = true
        assertEquals(200, frames(1).single())
        open = false
        assertEquals(0, frames(1).single())
    }

    @Test
    fun aParentThatAsksForItsSizeDoesNotDisturbIt() = runComposeUiTest {
        var open by mutableStateOf(false)
        setPage {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.width(1.dp).fillMaxHeight().testTag("line"))
                KuiCollapsible(open, Modifier.testTag("box")) { Box(Modifier.size(100.dp)) }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        val heights = mutableListOf(0)
        open = true
        heights += List(20) { frames(1).single().also { assertEquals(it, height("line"), "$heights") } }
        assertEquals(100, heights.last())
        open = false
        heights += List(20) { frames(1).single().also { assertEquals(it, height("line"), "$heights") } }
        assertEquals(0, heights.last())
        assertSmooth(heights, "beside a line")
    }

    @Test
    fun oneInsideAnotherOneOpens() = runComposeUiTest {
        var outer by mutableStateOf(false)
        var inner by mutableStateOf(false)
        setPage {
            KuiCollapsible(outer, Modifier.testTag("box").fillMaxWidth()) {
                Column {
                    Box(Modifier.size(50.dp))
                    KuiCollapsible(inner) { Box(Modifier.size(100.dp)) }
                }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        outer = true
        val heights = mutableListOf(0)
        heights += frames(4)
        inner = true
        heights += frames(40)
        assertEquals(150, heights.last())
        assertSmooth(heights, "one inside another one")
        inner = false
        heights += frames(20)
        assertEquals(50, heights.last())
        assertSmooth(heights, "one inside another one")
    }

    @Test
    fun screenReadersHearWhetherAButtonHasOpenedIt() = runComposeUiTest {
        var open by mutableStateOf(false)
        setPage(KuiMotion(0, 0)) {
            KuiButton({ open = !open }, Modifier.testTag("button").kuiExpands(open) { open = it }) { KuiButtonText("Details") }
            KuiCollapsible(open) { BasicText("Shown") }
        }
        onNodeWithTag("button").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
            .performSemanticsAction(SemanticsActions.Expand)
        onNodeWithText("Shown").assertExists()
        onNodeWithTag("button").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Expand))
            .performSemanticsAction(SemanticsActions.Collapse)
        onNodeWithText("Shown").assertDoesNotExist()
    }
}
