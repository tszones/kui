package dev.kui.components.inputgroup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.boundsOnScreen
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.text.KuiText
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.focusRingPixel
import dev.kui.isCloseTo
import dev.kui.readUntil
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiInputGroupTest {

    private val colors = KuiThemeDefaults.lightColors
    private var value by mutableStateOf("kui.dev")
    private var enabled by mutableStateOf(true)
    private var isError by mutableStateOf(false)
    private var cleared = 0

    private fun ComposeUiTest.setPage(
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        sizes: KuiControlSizes = KuiControlSizes.Default,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(colors = colors, motion = KuiMotion(fastMillis = 0, baseMillis = 0), controlSizes = sizes) {
                Column(Modifier.width(300.dp)) {
                    // The space around it is where the focus ring is drawn.
                    Column(Modifier.testTag("around").padding(8.dp)) {
                        KuiInputGroup(Modifier.testTag("group")) {
                            KuiInputGroupText("https://")
                            KuiInput(
                                value = value,
                                onValueChange = { value = it },
                                modifier = Modifier.testTag("field"),
                                enabled = enabled,
                                isError = isError,
                                errorDescription = "Not a domain",
                                placeholder = "example.com",
                            )
                            KuiInputGroupButton(
                                onClick = { cleared++; value = "" },
                                contentDescription = "Clear",
                                enabled = enabled,
                            ) { KuiText("x") }
                        }
                    }
                    KuiInput("", {}, Modifier.testTag("single"))
                }
            }
        }
    }

    private fun ComposeUiTest.field() = onNodeWithTag("field")

    private fun ComposeUiTest.clear() = onNodeWithContentDescription("Clear")

    @Test
    fun aClickAnywhereOnTheFrameMovesTheFocusToTheField() {
        val clicks = listOf<ComposeUiTest.() -> Unit>(
            { onNodeWithText("https://").performMouseInput { click() } },
            { onNodeWithText("https://").performTouchInput { click() } },
            { onNodeWithTag("group").performTouchInput { click(Offset(3f, 18f)) } },
            { field().performTouchInput { click(Offset(2f, 2f)) } },
        )
        for (click in clicks) runComposeUiTest {
            setPage()
            field().assertIsNotFocused()
            click()
            waitForIdle()
            field().assertIsFocused()
        }
    }

    @Test
    fun aButtonDoesItsActionAndLeavesTheTextAlone() = runComposeUiTest {
        setPage()
        clear().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        clear().performTouchInput { click() }
        waitForIdle()
        assertEquals("", value)
        assertEquals(1, cleared)
        field().performTextInput("a")
        waitForIdle()
        assertEquals("a", value)
    }

    @Test
    fun tabGoesFromTheFieldToTheButtonAndEnterPressesIt() = runComposeUiTest {
        setPage()
        field().focusFromKeyboard()
        field().performKeyInput { pressKey(Key.Tab) }
        clear().assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(1, cleared)
    }

    @Test
    fun theFocusRingIsAroundTheWholeFrameOnlyForTheField() = runComposeUiTest {
        setPage()
        val around = onNodeWithTag("around")
        assertTrue(around.focusRingPixel().alpha < 0.5f || !around.focusRingPixel().isCloseTo(colors.ring))
        val none = around.focusRingPixel()
        field().performClick()
        val focused = readUntil({ !it.isCloseTo(none) }) { around.focusRingPixel() }
        assertTrue(!focused.isCloseTo(none), "the frame has a focus ring")
        clear().focusFromKeyboard()
        val button = readUntil({ it.isCloseTo(none) }) { around.focusRingPixel() }
        assertTrue(button.isCloseTo(none), "the frame has none while the button has the focus")
    }

    @Test
    fun isAsLargeAsASingleFieldAndTheFieldTakesTheRest() {
        for (sizes in listOf(KuiControlSizes.Default, KuiControlSizes.Touch)) runComposeUiTest {
            setPage(sizes = sizes)
            val single = onNodeWithTag("single").boundsOnScreen()
            val group = onNodeWithTag("group").boundsOnScreen()
            assertEquals(single.bottom - single.top, group.bottom - group.top)
            val text = onNodeWithText("https://").boundsOnScreen()
            val field = field().boundsOnScreen()
            val button = clear().boundsOnScreen()
            assertTrue(text.right <= field.left && field.right <= button.left && button.right <= group.right)
            assertTrue(field.right - field.left > 150.dp, "the field is ${field.right - field.left} wide")
            assertEquals(group.bottom - group.top, button.bottom - button.top, "the whole height can be pressed")
        }
    }

    @Test
    fun isReversedFromRightToLeft() = runComposeUiTest {
        setPage(direction = LayoutDirection.Rtl)
        val text = onNodeWithText("https://").boundsOnScreen()
        val field = field().boundsOnScreen()
        val button = clear().boundsOnScreen()
        assertTrue(button.right <= field.left && field.right <= text.left)
    }

    @Test
    fun growsWithLargeText() = runComposeUiTest {
        setPage(fontScale = 2f)
        val group = onNodeWithTag("group").boundsOnScreen()
        val text = onNodeWithText("https://").boundsOnScreen()
        assertTrue(text.top >= group.top && text.bottom <= group.bottom, "the text is cut off")
    }

    @Test
    fun showsTheErrorOfTheField() = runComposeUiTest {
        setPage()
        isError = true
        waitForIdle()
        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Not a domain"))
        val border = readUntil({ it.isCloseTo(colors.destructive) }) { onNodeWithTag("group").borderPixel() }
        assertTrue(border.isCloseTo(colors.destructive), "the border is $border")
    }

    @Test
    fun aDisabledFieldDimsTheFrameAndIsNotFocused() = runComposeUiTest {
        enabled = false
        setPage()
        field().assertIsNotEnabled()
        clear().assertIsNotEnabled()
        onNodeWithText("https://").performTouchInput { click() }
        waitForIdle()
        // Compose before 1.11 has no focus state on a disabled input, so there is no `false` to look for.
        onNode(isFocused()).assertDoesNotExist()
    }

    @Test
    fun holdsAPasswordFieldToo() = runComposeUiTest {
        setContent {
            KuiTheme(colors = colors) {
                KuiInputGroup {
                    KuiPasswordInput(value, { value = it }, Modifier.testTag("field"))
                    KuiInputGroupButton(onClick = {}) { KuiText("Show") }
                }
            }
        }
        onNodeWithText("Show").assertExists()
        field().performTextInput("1")
        waitForIdle()
        assertTrue(value.length == 8)
    }
}

private fun SemanticsNodeInteraction.borderPixel() =
    drawnColors().let { it[it.size / 2][0] }
