package dev.kui.components.carousel

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.launch

@OptIn(ExperimentalTestApi::class)
class KuiCarouselTest {
    @Composable
    private fun Slides(pager: PagerState) {
        KuiCarousel(pager, Modifier.testTag("carousel").requiredWidth(320.dp)) { page ->
            check(page in 0 until pager.pageCount)
            BasicText("Content $page", Modifier.fillMaxWidth().height(120.dp))
        }
    }

    @Test
    fun controlsStopAtEachEndAndAnnounceTheSettledSlide() = runComposeUiTest {
        setContent { TestWindow { KuiTheme { Slides(rememberPagerState { 2 }) } } }
        val back = onNodeWithContentDescription("Previous slide")
        val next = onNodeWithContentDescription("Next slide")
        back.assertIsNotEnabled().performClick()
        onNodeWithText("Slide 1 of 2").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        next.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        assertTrue(next.getUnclippedBoundsInRoot().width >= 48.dp)
        next.performClick()
        onNodeWithText("Content 1").assertIsDisplayed()
        next.assertIsNotEnabled().performClick()
        onNodeWithText("Slide 2 of 2").assertIsDisplayed()
        back.performClick()
        onNodeWithText("Content 0").assertIsDisplayed()
    }

    @Test
    fun aShorterListClampsThePageAndAnEmptyListHasNoControlsOrContent() = runComposeUiTest {
        var count by mutableIntStateOf(5)
        lateinit var jump: (Int) -> Unit
        setContent {
            TestWindow {
                KuiTheme {
                    val state = rememberPagerState(initialPage = 4) { count }
                    val scope = rememberCoroutineScope()
                    jump = { scope.launch { state.scrollToPage(it) } }
                    Slides(state)
                }
            }
        }
        onNodeWithText("Content 4").assertIsDisplayed()
        count = 2
        onNodeWithText("Content 1").assertIsDisplayed()
        onNodeWithText("Slide 2 of 2").assertIsDisplayed()
        count = 0
        onNodeWithTag("carousel").assertDoesNotExist()
        count = 1
        onNodeWithText("Content 0").assertIsDisplayed()
        onNodeWithContentDescription("Next slide").assertDoesNotExist()
        count = 6
        waitForIdle()
        runOnIdle { jump(3) }
        onNodeWithText("Slide 4 of 6").assertIsDisplayed()
        mainClock.advanceTimeBy(10000)
        onNodeWithText("Content 3").assertIsDisplayed()
    }

    @Test
    fun keyboardFocusSurvivesTheLastPageInEitherDirection() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            setContent { TestWindow(direction = direction) { KuiTheme { Slides(rememberPagerState { 4 }) } } }
            val next = onNodeWithContentDescription("Next slide")
            next.focusFromKeyboard()
            fun press(key: Key, page: Int) {
                onNode(isFocused()).performKeyInput { pressKey(key) }
                next.assertIsFocused()
                onNodeWithText("Content $page").assertIsDisplayed()
            }
            val rtl = direction == LayoutDirection.Rtl
            press(if (rtl) Key.DirectionLeft else Key.DirectionRight, 1)
            press(Key.MoveEnd, 3)
            press(Key.Enter, 3)
            press(if (rtl) Key.DirectionRight else Key.DirectionLeft, 2)
            press(Key.MoveHome, 0)
            press(Key.Enter, 1)
        }
    }

    @Test
    fun aVerticalSwipeGoesToTheParentAndHorizontalSwipesFollowReadingOrder() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            lateinit var scroll: ScrollState
            lateinit var pager: PagerState
            setContent {
                TestWindow(direction = direction) {
                    KuiTheme {
                        scroll = rememberScrollState()
                        Column(Modifier.height(300.dp).verticalScroll(scroll)) {
                            pager = rememberPagerState { 3 }
                            Slides(pager)
                            Spacer(Modifier.height(600.dp))
                        }
                    }
                }
            }
            val sign = if (direction == LayoutDirection.Rtl) 1f else -1f
            val first = onNodeWithText("Content 0")
            first.assertIsDisplayed()
            first.performTouchInput {
                down(center)
                moveBy(Offset(sign * viewConfiguration.touchSlop, 0f))
                moveBy(Offset(sign * width / 4, 0f))
            }
            waitForIdle()
            assertTrue(pager.currentPageOffsetFraction > 0f, "$direction dragging ${first.getUnclippedBoundsInRoot()}")
            first.performTouchInput {
                moveBy(Offset(sign * width / 2, 0f))
                up()
            }
            onNodeWithText("Slide 2 of 3").assertIsDisplayed()
            assertEquals(0, scroll.value)
            val second = onNodeWithText("Content 1")
            second.performTouchInput {
                down(center)
                moveBy(Offset(0f, -viewConfiguration.touchSlop))
                moveBy(Offset(0f, -40f))
            }
            waitForIdle()
            second.performTouchInput { up() }
            waitForIdle()
            assertTrue(scroll.value > 0)
            onNodeWithText("Slide 2 of 3").assertExists()
        }
    }

    @Test
    fun aSlideThatFillsTheFrameLeavesRoomForTheControls() = runComposeUiTest {
        setContent {
            TestWindow {
                KuiTheme {
                    KuiCarousel(rememberPagerState { 2 }, Modifier.requiredWidth(320.dp).height(200.dp)) {
                        Box(Modifier.fillMaxSize().testTag("frame"))
                    }
                }
            }
        }
        val slide = onNodeWithTag("frame").assertIsDisplayed().getUnclippedBoundsInRoot()
        val next = onNodeWithContentDescription("Next slide").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(slide.bottom <= next.top)
        assertTrue(next.bottom <= slide.top + 200.dp)
    }

    @Test
    fun zeroMotionJumpsAndLongTranslationsWrapBetweenTheButtons() = runComposeUiTest {
        lateinit var state: PagerState
        val long = "Photograph number one in the weekend collection"
        setContent {
            TestWindow(fontScale = 2f) {
                KuiTheme(motion = KuiMotion(0, 0)) {
                    state = rememberPagerState { 3 }
                    KuiCarousel(state, Modifier.requiredWidth(320.dp), "Back", "Forward", { _, _ -> long }) {
                        Box(Modifier.height(64.dp))
                    }
                }
            }
        }
        val text = onNodeWithText(long).getUnclippedBoundsInRoot()
        val next = onNodeWithContentDescription("Forward")
        assertTrue(text.left >= onNodeWithContentDescription("Back").getUnclippedBoundsInRoot().right)
        assertTrue(text.right <= next.getUnclippedBoundsInRoot().left)
        mainClock.autoAdvance = false
        next.performClick()
        mainClock.advanceTimeByFrame()
        waitForIdle()
        assertEquals(1, state.settledPage)
        assertEquals(0f, state.currentPageOffsetFraction)
    }
}
