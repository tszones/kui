package dev.kui.components.spinner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.drawnColors
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiSpinnerTest {

    private fun ComposeUiTest.setSpinner(
        motion: KuiMotion = KuiMotion.Default,
        spinner: @Composable () -> Unit,
    ) {
        // Infinite animations only run in tests while the clock is advanced by hand.
        mainClock.autoAdvance = false
        setContent {
            KuiTheme(appearance = KuiAppearance.Light, motion = motion) {
                Box(Modifier.testTag("surface").background(Color.White)) { spinner() }
            }
        }
        mainClock.advanceTimeByFrame()
    }

    @Test
    fun reportsIndeterminateProgressWithADescription() = runComposeUiTest {
        setSpinner { KuiSpinner(contentDescription = "Loading invoices") }
        onNodeWithContentDescription("Loading invoices")
            .assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
            .assertWidthIsEqualTo(16.dp)
            .assertHeightIsEqualTo(16.dp)
    }

    @Test
    fun withoutADescriptionItHasNoSemantics() = runComposeUiTest {
        setSpinner { KuiSpinner(Modifier.testTag("spinner"), size = 24.dp, contentDescription = null) }
        val node = onNodeWithTag("spinner").assertWidthIsEqualTo(24.dp).assertHeightIsEqualTo(24.dp)
        assertEquals(listOf("TestTag"), node.fetchSemanticsNode().config.map { it.key.name })
    }

    @Test
    fun turnsOnceEvery800Milliseconds() = runComposeUiTest {
        setSpinner { KuiSpinner(size = 32.dp) }
        val start = onNodeWithTag("surface").drawnColors()
        mainClock.advanceTimeBy(400)
        val half = onNodeWithTag("surface").drawnColors()
        assertNotEquals(start, half)
        mainClock.advanceTimeBy(400)
        assertEquals(start, onNodeWithTag("surface").drawnColors())
    }

    @Test
    fun standsStillWithoutMotion() = runComposeUiTest {
        setSpinner(KuiMotion(fastMillis = 0, baseMillis = 0)) { KuiSpinner(size = 32.dp, color = Color.Red) }
        val start = onNodeWithTag("surface").drawnColors()
        mainClock.advanceTimeBy(300)
        assertEquals(start, onNodeWithTag("surface").drawnColors())
        // The arc covers the upper right quarter; the ring opposite is fainter.
        assertTrue(start[5][26].isCloseTo(Color.Red), "arc is ${start[5][26]}")
        assertTrue(start[26][5].green in 0.5f..0.8f, "ring is ${start[26][5]}")
    }

    @Test
    fun loadingButtonsStayOneBusyNode() = runComposeUiTest {
        setSpinner {
            KuiButton(onClick = {}, loading = true) { KuiButtonText("Saving") }
            KuiIconButton("Sync", onClick = {}, loading = true) {}
        }
        val busy = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading")
        val quiet = SemanticsMatcher.keyNotDefined(SemanticsProperties.ProgressBarRangeInfo)
        onNodeWithText("Saving").assert(busy).assert(quiet)
        onNodeWithContentDescription("Sync").assert(busy).assert(quiet)
        onNodeWithContentDescription("Loading").assertDoesNotExist()
        onNodeWithText("Saving").assertIsNotEnabled()
        onNodeWithContentDescription("Sync").assertIsNotEnabled()
    }
}
