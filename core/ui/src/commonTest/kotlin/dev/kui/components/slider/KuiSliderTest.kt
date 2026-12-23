package dev.kui.components.slider

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.boundsOnScreen
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The slider is 216dp wide with a thumb of 16dp, so that a value of 1 is 2dp. */
@OptIn(ExperimentalTestApi::class)
class KuiSliderTest {

    private val colors = KuiThemeDefaults.lightColors
    private var value by mutableStateOf(50f)
    private var range by mutableStateOf(20f..80f)
    private var finished = 0
    private val scroll = ScrollState(0)

    private fun xOf(value: Float) = 8f + value * 2f

    private fun ComposeUiTest.setPage(
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(direction = direction) {
            KuiTheme(colors = colors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                Column(Modifier.height(300.dp).fillMaxWidth().verticalScroll(scroll)) {
                    Box(Modifier.padding(20.dp).width(216.dp)) { content() }
                    Box(Modifier.height(1000.dp))
                }
            }
        }
    }

    private fun ComposeUiTest.setSlider(
        direction: LayoutDirection = LayoutDirection.Ltr,
        valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
        step: Float = 1f,
        enabled: Boolean = true,
        valueText: ((Float) -> String)? = null,
    ) = setPage(direction) {
        KuiSlider(
            value = value,
            onValueChange = { value = it },
            modifier = Modifier.testTag("slider").semantics { contentDescription = "Volume" },
            valueRange = valueRange,
            step = step,
            enabled = enabled,
            valueText = valueText,
            onValueChangeFinished = { finished++ },
        )
    }

    private fun ComposeUiTest.setRange(direction: LayoutDirection = LayoutDirection.Ltr) = setPage(direction) {
        KuiRangeSlider(
            value = range,
            onValueChange = { range = it },
            modifier = Modifier.testTag("slider"),
            startDescription = "From",
            endDescription = "To",
            onValueChangeFinished = { finished++ },
        )
    }

    private fun ComposeUiTest.slider() = onNodeWithTag("slider")

    private fun ComposeUiTest.press(node: SemanticsNodeInteraction, key: Key, shift: Boolean = false) {
        node.performKeyInput { if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key) }
        waitForIdle()
    }

    // Keyboard

    @Test
    fun theKeysOfRadixMoveTheThumb() = runComposeUiTest {
        setSlider()
        slider().focusFromKeyboard()
        val expected = listOf(
            Key.DirectionRight to 51f, Key.DirectionUp to 52f, Key.DirectionLeft to 51f, Key.DirectionDown to 50f,
            Key.PageUp to 60f, Key.PageDown to 50f, Key.MoveHome to 0f, Key.DirectionLeft to 0f, Key.MoveEnd to 100f,
            Key.PageUp to 100f,
        )
        for ((key, result) in expected) {
            press(slider(), key)
            assertEquals(result, value, "after $key")
        }
        press(slider(), Key.DirectionLeft, shift = true)
        assertEquals(90f, value)
        assertEquals(9, finished, "once for each key that changed the value")
    }

    @Test
    fun leftAndRightAreReversedFromRightToLeft() = runComposeUiTest {
        setSlider(LayoutDirection.Rtl)
        slider().focusFromKeyboard()
        press(slider(), Key.DirectionLeft)
        assertEquals(51f, value)
        press(slider(), Key.DirectionRight)
        assertEquals(50f, value)
        press(slider(), Key.DirectionUp)
        assertEquals(51f, value)
        press(slider(), Key.MoveHome)
        assertEquals(0f, value)
    }

    @Test
    fun stepsStayExactAndEndAtTheRange() = runComposeUiTest {
        value = 0f
        setSlider(valueRange = 0f..1f, step = 0.1f)
        slider().focusFromKeyboard()
        for (expected in listOf(0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1f, 1f)) {
            press(slider(), Key.DirectionRight)
            assertEquals(expected, value)
        }
    }

    @Test
    fun withoutStepsAKeyMovesByAHundredth() = runComposeUiTest {
        value = 0.5f
        setSlider(valueRange = 0f..1f, step = 0f)
        slider().focusFromKeyboard()
        press(slider(), Key.DirectionRight)
        assertEquals(0.51f, value, 0.0001f)
        slider().performMouseInput { click(Offset(xOf(25.5f), 18f)) }
        waitForIdle()
        assertEquals(0.255f, value, 0.001f)
    }

    // Mouse and finger

    @Test
    fun theMouseSetsTheValueWhereItIsPressedAndDrags() = runComposeUiTest {
        setSlider()
        slider().performMouseInput {
            moveTo(Offset(xOf(20f), 18f))
            press()
        }
        waitForIdle()
        assertEquals(20f, value)
        assertEquals(0, finished)
        slider().performMouseInput { moveTo(Offset(xOf(33f), 60f)) }
        waitForIdle()
        assertEquals(33f, value)
        slider().performMouseInput { moveTo(Offset(900f, 18f)) }
        waitForIdle()
        assertEquals(100f, value)
        slider().performMouseInput { release() }
        waitForIdle()
        assertEquals(1, finished)
        slider().assertIsFocused()
    }

    @Test
    fun theThumbDoesNotJumpWhenItIsPressedBesideItsMiddle() = runComposeUiTest {
        setSlider()
        slider().performMouseInput {
            moveTo(Offset(xOf(53f), 18f))
            press()
        }
        waitForIdle()
        assertEquals(50f, value)
        slider().performMouseInput { moveTo(Offset(xOf(63f), 18f)); release() }
        waitForIdle()
        assertEquals(60f, value)
    }

    @Test
    fun aTapMovesTheThumb() = runComposeUiTest {
        setSlider()
        slider().performTouchInput { click(Offset(xOf(10f), 18f)) }
        waitForIdle()
        assertEquals(10f, value)
        assertEquals(1, finished)
    }

    @Test
    fun aFingerThatMovesSidewaysDrags() = runComposeUiTest {
        setSlider()
        slider().performTouchInput {
            down(Offset(xOf(50f), 18f))
            moveBy(Offset(30f, 4f))
            moveTo(Offset(xOf(80f), 24f))
        }
        waitForIdle()
        assertEquals(80f, value)
        assertEquals(0, finished)
        slider().performTouchInput { moveTo(Offset(xOf(70f), 90f)); up() }
        waitForIdle()
        assertEquals(70f, value)
        assertEquals(1, finished)
        assertEquals(0, scroll.value, "the page stays while the thumb is dragged")
    }

    @Test
    fun aFingerThatMovesUpScrollsThePageAndNotTheThumb() = runComposeUiTest {
        setSlider()
        slider().performTouchInput {
            down(Offset(xOf(20f), 18f))
            repeat(6) { moveBy(Offset(1f, -20f)) }
            up()
        }
        waitForIdle()
        assertEquals(50f, value)
        assertEquals(0, finished)
        assertTrue(scroll.value > 50, "scrolled by ${scroll.value}")
    }

    @Test
    fun positionsAreReversedFromRightToLeft() = runComposeUiTest {
        setSlider(LayoutDirection.Rtl)
        slider().performTouchInput { click(Offset(xOf(10f), 18f)) }
        waitForIdle()
        assertEquals(90f, value)
    }

    @Test
    fun aDisabledSliderDoesNothing() = runComposeUiTest {
        setSlider(enabled = false)
        slider().assertIsNotEnabled()
        slider().performMouseInput { click(Offset(20f, 18f)) }
        slider().performTouchInput { click(Offset(20f, 18f)) }
        waitForIdle()
        assertEquals(50f, value)
    }

    // Range

    @Test
    fun theCloserThumbMovesAndStopsAtTheOther() = runComposeUiTest {
        setRange()
        slider().performMouseInput { click(Offset(xOf(30f), 18f)) }
        waitForIdle()
        assertEquals(30f..80f, range)
        slider().performMouseInput { click(Offset(xOf(70f), 18f)) }
        waitForIdle()
        assertEquals(30f..70f, range)
        slider().performTouchInput {
            down(Offset(xOf(30f), 18f))
            moveBy(Offset(40f, 0f))
            moveTo(Offset(xOf(95f), 18f))
            up()
        }
        waitForIdle()
        assertEquals(70f..70f, range)
    }

    @Test
    fun thumbsThatMeetCanBeDraggedApartInBothDirections() {
        runComposeUiTest {
            range = 100f..100f
            setRange()
            slider().performTouchInput {
                down(Offset(xOf(100f), 18f))
                moveBy(Offset(-30f, 0f))
                moveTo(Offset(xOf(40f), 18f))
                up()
            }
            waitForIdle()
            assertEquals(40f..100f, range)
        }
        runComposeUiTest {
            range = 0f..0f
            setRange()
            slider().performMouseInput {
                moveTo(Offset(xOf(0f), 18f))
                press()
                moveTo(Offset(xOf(30f), 18f))
                release()
            }
            waitForIdle()
            assertEquals(0f..30f, range)
        }
    }

    @Test
    fun eachThumbHasItsOwnFocusNameAndValue() = runComposeUiTest {
        setRange()
        val from = onNodeWithContentDescription("From")
        val to = onNodeWithContentDescription("To")
        from.focusFromKeyboard()
        press(from, Key.DirectionRight)
        assertEquals(21f..80f, range)
        press(from, Key.Tab)
        to.assertIsFocused()
        press(to, Key.MoveHome)
        assertEquals(21f..21f, range)
        to.assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(21f, 0f..100f, 99)))
    }

    // Look and screen readers

    @Test
    fun screenReadersReadAndChangeTheValue() = runComposeUiTest {
        setSlider(step = 10f, valueText = { "${it.toInt()} decibels" })
        slider()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Volume")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(50f, 0f..100f, 9)))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "50 decibels"))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(58f) }
        waitForIdle()
        assertEquals(60f, value)
        assertEquals(1, finished)
    }

    @Test
    fun theTrackIsFilledUpToTheThumb() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            value = 25f
            setSlider(direction)
            val row = slider().drawnColors()[18]
            val low = if (direction == LayoutDirection.Ltr) row[20] else row[195]
            val high = if (direction == LayoutDirection.Ltr) row[195] else row[20]
            assertTrue(low.isCloseTo(colors.primary), "$direction: $low")
            // The picture that Android 16 takes has the window behind it, which is almost white.
            assertTrue(high.compositeOver(Color.White).red > 0.7f, "$direction: $high")
        }
    }

    @Test
    fun valuesOutsideOfTheRangeAreDrawnAtTheEnd() = runComposeUiTest {
        value = 500f
        setSlider()
        slider().focusFromKeyboard()
        press(slider(), Key.DirectionLeft)
        assertEquals(99f, value)
    }

    @Test
    fun isHighEnoughForAFinger() = runComposeUiTest {
        setContent {
            KuiTheme(colors = colors, controlSizes = KuiControlSizes.Touch) { KuiSlider(0f, {}, Modifier.testTag("slider")) }
        }
        val bounds = slider().boundsOnScreen()
        assertEquals(40f, (bounds.bottom - bounds.top).value, 0.5f)
    }
}
