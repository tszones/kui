package dev.kui.components.tooltip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.overlay.KuiSide
import dev.kui.focusFromKeyboard
import dev.kui.popupsAreInTheSameWindow
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiTooltipTest {

    private var clicks = 0

    private fun ComposeUiTest.setPage(content: @Composable () -> Unit = { Control("A") }) = setContent {
        KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
        }
    }

    @Composable
    private fun Control(name: String, enabled: Boolean = true, side: KuiSide = KuiSide.Top) =
        KuiTooltip("About $name", side = side) {
            KuiButton({ clicks++ }, Modifier.testTag(name), enabled = enabled) { KuiButtonText(name) }
        }

    private fun ComposeUiTest.tooltip(name: String = "A") = onNodeWithText("About $name")

    /** Lets time pass, but not so much that a delay ends on its own. */
    private fun ComposeUiTest.wait(millis: Long) {
        mainClock.advanceTimeBy(millis)
        waitForIdle()
    }

    private fun ComposeUiTest.hover(name: String) = onNodeWithTag(name).performMouseInput { moveTo(center) }

    /** Moves away. After an `exit()` on the control, Compose 1.10 takes the mouse to be there still. */
    private fun ComposeUiTest.leave(name: String) = onNodeWithTag(name).performMouseInput { moveTo(bottomCenter + Offset(0f, 60f)) }

    @Test
    fun showsAfterTheMouseHasRested() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage()
        hover("A")
        wait(400)
        tooltip().assertDoesNotExist()
        onNodeWithTag("A").performMouseInput { moveBy(Offset(2f, 0f)) }
        wait(200)
        tooltip().assertIsDisplayed()
        leave("A")
        wait(200)
        tooltip().assertDoesNotExist()
    }

    @Test
    fun theMouseMayMoveOntoIt() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage()
        hover("A")
        wait(600)
        leave("A")
        tooltip().performMouseInput { moveTo(center) }
        wait(1000)
        tooltip().assertIsDisplayed()
        tooltip().performMouseInput { moveTo(topCenter - Offset(0f, 60f)) }
        wait(300)
        tooltip().assertDoesNotExist()
    }

    @Test
    fun theNextOneShowsAtOnceButOnlyForAWhile() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage { Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { Control("A"); Control("B") } }
        hover("A")
        wait(600)
        tooltip("A").assertIsDisplayed()
        leave("A")
        hover("B")
        wait(50)
        tooltip("B").assertIsDisplayed()
        tooltip("A").assertDoesNotExist()
        leave("B")
        wait(600)
        hover("A")
        wait(100)
        tooltip("A").assertDoesNotExist()
    }

    @Test
    fun aClickHidesItUntilTheMouseComesBack() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage()
        hover("A")
        wait(600)
        onNodeWithTag("A").performMouseInput { click() }
        wait(1000)
        tooltip().assertDoesNotExist()
        assertEquals(1, clicks)
        onNodeWithTag("A").performMouseInput { moveBy(Offset(1f, 0f)) }
        wait(1000)
        tooltip().assertDoesNotExist()
    }

    @Test
    fun showsForKeyboardFocusAndEscapeHidesIt() = runComposeUiTest {
        setPage()
        onNodeWithTag("A").focusFromKeyboard()
        waitForIdle()
        tooltip().assertIsDisplayed()
        onNodeWithTag("A").assertIsFocused()
        onNodeWithTag("A").performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        tooltip().assertDoesNotExist()
        onNodeWithTag("A").assertIsFocused()
    }

    @Test
    fun aHeldFingerShowsItAndDoesNotClick() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage()
        onNodeWithTag("A").performTouchInput { down(center) }
        wait(1000)
        tooltip().assertIsDisplayed()
        onNodeWithTag("A").performTouchInput { up() }
        wait(500)
        tooltip().assertIsDisplayed()
        wait(1500)
        tooltip().assertDoesNotExist()
        assertEquals(0, clicks)
    }

    @Test
    fun aTapOnlyClicks() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage()
        onNodeWithTag("A").performTouchInput { click() }
        wait(1000)
        tooltip().assertDoesNotExist()
        assertEquals(1, clicks)
    }

    @Test
    fun worksOnADisabledControl() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage { Control("A", enabled = false) }
        hover("A")
        wait(600)
        tooltip().assertIsDisplayed()
    }

    @Test
    fun screenReadersReadItWhenItShows() = runComposeUiTest {
        setPage()
        onNodeWithTag("A").focusFromKeyboard()
        waitForIdle()
        tooltip().assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun turnsOverAtTheEdgeOfTheWindow() = runComposeUiTest {
        if (!popupsAreInTheSameWindow) return@runComposeUiTest
        setContent {
            KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                Box(Modifier.fillMaxSize()) { Control("A") }
            }
        }
        onNodeWithTag("A").focusFromKeyboard()
        waitForIdle()
        val control = onNodeWithTag("A").getBoundsInRoot()
        val shown = tooltip().getBoundsInRoot()
        assertTrue(shown.top >= control.bottom, "below the control: $shown, $control")
        assertTrue(shown.left >= 8.dp, "away from the edge: $shown")
    }
}
