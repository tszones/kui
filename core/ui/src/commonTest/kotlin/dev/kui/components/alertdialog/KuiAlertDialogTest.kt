package dev.kui.components.alertdialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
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
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.TestBack
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.input.KuiInput
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.pressBackKey
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiAlertDialogTest {

    private val still = KuiMotion(fastMillis = 0, baseMillis = 0)
    private val back = TestBack()
    private var open by mutableStateOf(false)
    private var confirmed = 0
    private var cancelled = 0

    private fun ComposeUiTest.setPage(
        motion: KuiMotion = still,
        title: String = "Delete Aurora?",
        description: String? = "This cannot be undone.",
        confirmEnabled: Boolean = true,
        loading: Boolean = false,
        destructive: Boolean = true,
        dark: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: (@Composable () -> Unit)? = null,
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
                        KuiAlertDialog(
                            open = open,
                            title = title,
                            description = description,
                            confirmLabel = "Delete",
                            onConfirm = {
                                confirmed += 1
                                open = false
                            },
                            onCancel = {
                                cancelled += 1
                                open = false
                            },
                            modifier = Modifier.testTag("dialog"),
                            destructive = destructive,
                            confirmEnabled = confirmEnabled,
                            loading = loading,
                            content = content,
                        )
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

    @Test
    fun aClickBesideItDoesNothing() = runComposeUiTest {
        setPage()
        show()
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        onNodeWithTag("dialog").assertIsDisplayed()
        assertEquals(0, cancelled + confirmed)
    }

    @Test
    fun escapeCancels() = runComposeUiTest {
        setPage()
        show()
        back.press(this)
        onNodeWithTag("dialog").assertDoesNotExist()
        assertEquals(1, cancelled)
        assertEquals(0, confirmed)
    }

    @Test
    fun theButtonsAnswer() = runComposeUiTest {
        setPage()
        show()
        onNodeWithText("Cancel").performClick()
        onNodeWithTag("dialog").assertDoesNotExist()
        assertEquals(1 to 0, cancelled to confirmed)
        show()
        onNodeWithText("Delete").performClick()
        onNodeWithTag("dialog").assertDoesNotExist()
        assertEquals(1 to 1, cancelled to confirmed)
    }

    @Test
    fun focusStartsOnCancelAndReturnsToTheTrigger() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").focusFromKeyboard()
        onNodeWithTag("trigger").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithText("Cancel").assertIsFocused()
        // Enter again, as someone does who holds the key a little too long.
        press(Key.Enter)
        onNodeWithTag("dialog").assertDoesNotExist()
        assertEquals(1 to 0, cancelled to confirmed)
        onNodeWithTag("trigger").assertIsFocused()
    }

    @Test
    fun tabGoesBetweenTheTwoButtons() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").focusFromKeyboard()
        show()
        onNodeWithText("Cancel").assertIsFocused()
        press(Key.Tab)
        onNodeWithText("Delete").assertIsFocused()
        press(Key.Tab)
        onNodeWithText("Cancel").assertIsFocused()
    }

    @Test
    fun aFieldThatAskedForFocusKeepsIt() = runComposeUiTest {
        setPage(confirmEnabled = false) {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            KuiInput("", {}, Modifier.testTag("name").focusRequester(focus))
        }
        show()
        onNodeWithTag("name").assertIsFocused()
        onNodeWithText("Delete").assertIsNotEnabled().performClick()
        assertEquals(0, confirmed)
    }

    @Test
    fun whileLoadingOnlyCancelWorks() = runComposeUiTest {
        setPage(loading = true)
        show()
        onNodeWithText("Delete").assertIsNotEnabled().performClick()
        assertEquals(0, confirmed)
        onNodeWithTag("dialog").assertIsDisplayed()
        onNodeWithText("Cancel").performClick()
        assertEquals(1, cancelled)
    }

    @Test
    fun isReadAsAnAlert() = runComposeUiTest {
        setPage()
        show()
        onNodeWithTag("dialog")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Alert, Delete Aurora?"))
            .assertContentDescriptionEquals("Alert, Delete Aurora?\nThis cannot be undone.")
    }

    @Test
    fun theDescriptionIsOptional() = runComposeUiTest {
        setPage(description = null)
        show()
        onNodeWithTag("dialog").assertContentDescriptionEquals("Alert, Delete Aurora?")
    }

    @Test
    fun onlyADestructiveConfirmationIsRed() {
        for (dark in listOf(false, true)) for (destructive in listOf(true, false)) runComposeUiTest {
            open = false
            setPage(destructive = destructive, dark = dark)
            show()
            val colors = if (dark) neutralDarkColors() else neutralLightColors()
            val fill = when {
                !destructive -> colors.primary
                // The palette's red is too bright behind a light label.
                dark -> colors.destructive.copy(alpha = 0.6f).compositeOver(colors.card)
                else -> colors.destructive
            }
            val drawn = onNodeWithText("Delete").drawnColors().let { it[it.size / 2][4] }
            assertTrue(drawn.isCloseTo(fill), "destructive=$destructive dark=$dark: $drawn, not $fill")
        }
    }

    @Test
    fun cancelComesFirstInTheDirectionOfReading() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            open = false
            setPage(direction = direction)
            show()
            val cancel = onNodeWithText("Cancel").getUnclippedBoundsInRoot()
            val confirm = onNodeWithText("Delete").getUnclippedBoundsInRoot()
            assertTrue((cancel.right <= confirm.left) == (direction == LayoutDirection.Ltr), "$direction")
        }
    }

    @Test
    fun bothButtonsCanBeReachedWithLongTextAt200Percent() = runComposeUiTest {
        setPage(description = "Everything in it is removed for everyone. ".repeat(30), fontScale = 2f)
        show()
        onNodeWithText("Delete Aurora?").performScrollTo().assertIsDisplayed()
        onNodeWithText("Cancel").performScrollTo().assertIsDisplayed()
        onNodeWithText("Delete").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun longContentScrollsBetweenTitleAndButtons() = runComposeUiTest {
        setPage {
            Column { repeat(40) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) } }
        }
        show()
        onNodeWithTag("row39").performScrollTo().assertIsDisplayed()
        onNodeWithText("Delete Aurora?").assertIsDisplayed()
        onNodeWithText("Delete").assertIsDisplayed()
    }

    @Test
    fun aDoubleClickConfirmsOnce() = runComposeUiTest {
        setPage(motion = KuiMotion(fastMillis = 1000, baseMillis = 0))
        show()
        mainClock.autoAdvance = false
        onNodeWithText("Delete").performMouseInput { click() }
        mainClock.advanceTimeBy(100)
        onNodeWithText("Delete").performMouseInput { click() }
        mainClock.advanceTimeBy(100)
        assertEquals(1, confirmed)
        if (pressBackKey == null) back.send(this)
        mainClock.advanceTimeByFrame()
        assertEquals(0, cancelled)
        mainClock.autoAdvance = true
        onNodeWithTag("dialog").assertDoesNotExist()
    }
}
