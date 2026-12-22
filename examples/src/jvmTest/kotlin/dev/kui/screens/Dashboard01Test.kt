package dev.kui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.previews.ExampleShop
import dev.kui.previews.exampleReport
import dev.kui.screens.dashboard01.DashboardEvent
import dev.kui.screens.dashboard01.DashboardPage
import dev.kui.screens.dashboard01.DashboardRange
import dev.kui.screens.dashboard01.DashboardReport
import dev.kui.screens.dashboard01.DashboardScreen
import dev.kui.screens.dashboard01.after
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class Dashboard01Test {
    private var state by mutableStateOf(ExampleShop)
    private val events = mutableListOf<DashboardEvent>()

    private fun ComposeUiTest.show(width: Dp = 390.dp, height: Dp = 760.dp) = setContent {
        KuiTheme {
            Box(Modifier.requiredSize(width, height)) {
                DashboardScreen(state, onEvent = {
                    events += it
                    state = state.after(it)
                })
            }
        }
    }

    private fun ComposeUiTest.chart() = onNodeWithContentDescription("Sales: ", substring = true)

    private fun ComposeUiTest.shown() = chart().fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    @Test
    fun theOldNumbersStayWhileNewOnesLoad() = runComposeUiTest {
        show()
        onNodeWithText("7 days").performClick()
        waitForIdle()
        assertEquals(DashboardRange.Week, state.range)
        assertTrue(state.refreshing)
        chart().assertExists()
        state = state.copy(report = exampleReport(DashboardRange.Week), refreshing = false)
        waitForIdle()
        chart().assertExists()
    }

    @Test
    fun theArrowKeysMoveThroughTheChart() = runComposeUiTest {
        show()
        assertNull(shown())
        chart().requestFocus()
        waitForIdle()
        assertTrue(assertNotNull(shown()).startsWith("Dec 22, "))
        chart().performKeyInput { pressKey(Key.DirectionLeft) }
        assertTrue(assertNotNull(shown()).startsWith("Dec 21, "))
        chart().performKeyInput { pressKey(Key.MoveHome); pressKey(Key.DirectionLeft) }
        assertTrue(assertNotNull(shown()).startsWith("Nov 23, "))
    }

    @Test
    fun theMouseShowsTheNearestDay() = runComposeUiTest {
        show()
        chart().performMouseInput { moveTo(Offset(width - 1f, height / 2f)) }
        assertTrue(assertNotNull(shown()).startsWith("Dec 22, "))
        chart().performMouseInput { exit(Offset(-20f, -20f)) }
        assertNull(shown())
    }

    @Test
    fun aTapShowsADayAndScrollingDoesNot() = runComposeUiTest {
        show(height = 600.dp)
        chart().performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(0f, -20f)) }
            up()
        }
        waitForIdle()
        assertNull(shown())
        chart().performScrollTo().performTouchInput { down(centerRight - Offset(2f, 0f)); up() }
        waitForIdle()
        assertTrue(assertNotNull(shown()).startsWith("Dec 22, "))
    }

    @Test
    fun anErrorOffersToTryAgain() = runComposeUiTest {
        state = state.copy(error = "There is no connection.")
        show()
        onNodeWithText("Try again").performClick()
        waitForIdle()
        assertNull(state.error)
        assertTrue(state.refreshing)
    }

    @Test
    fun withoutOrdersItSaysWhatToDo() = runComposeUiTest {
        state = state.copy(report = DashboardReport(emptyList(), emptyList(), emptyList(), emptyList()))
        show()
        onNodeWithText("Copy link to shop").performClick()
        assertEquals<List<DashboardEvent>>(listOf(DashboardEvent.ShareShop), events)
    }

    @Test
    fun anOrderAndAPageOpen() = runComposeUiTest {
        show(width = 1000.dp)
        // A row would only scroll its table, and that goes sideways.
        onNodeWithContentDescription("Newest orders").performScrollTo()
        onNodeWithText("Priya Nair").performClick()
        assertEquals<DashboardEvent>(DashboardEvent.OpenOrder("#2046"), events.last())
        onNodeWithText("Customers").performClick()
        waitForIdle()
        assertEquals(DashboardPage.Customers, state.page)
        assertFalse(events.any { it is DashboardEvent.RangeChange })
        // The page has the same title.
        onNode(hasText("Customers") and isSelectable()).assertIsSelected()
    }
}
