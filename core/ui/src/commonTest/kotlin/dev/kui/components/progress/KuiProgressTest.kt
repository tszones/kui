package dev.kui.components.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.contrast
import dev.kui.drawnColors
import dev.kui.isCloseTo
import dev.kui.theme.KuiColors
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiProgressTest {

    private var progress by mutableFloatStateOf(0f)

    private fun ComposeUiTest.setProgress(
        colors: KuiColors = KuiThemeDefaults.lightColors,
        motion: KuiMotion = KuiMotion(fastMillis = 0, baseMillis = 0),
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) = setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            KuiTheme(colors = colors, motion = motion) {
                Box(Modifier.width(200.dp).testTag("surface").background(colors.background)) {
                    KuiProgress(progress, Modifier.semantics { contentDescription = "Upload" })
                }
            }
        }
    }

    /** Colors along the middle of the bar; one pixel per dp. */
    private fun ComposeUiTest.bar(): List<Color> = onNodeWithTag("surface").drawnColors()[4]

    private fun List<Color>.filled(color: Color) = count { it.isCloseTo(color) }

    @Test
    fun reportsItsValueOnTheNamedNode() = runComposeUiTest {
        progress = 0.25f
        setProgress()
        onNodeWithContentDescription("Upload")
            .assertRangeInfoEquals(ProgressBarRangeInfo(0.25f, 0f..1f))
            .assertWidthIsEqualTo(200.dp)
            .assertHeightIsEqualTo(8.dp)
    }

    @Test
    fun clampsValuesOutsideTheRange() = runComposeUiTest {
        setProgress()
        for ((given, reported) in listOf(-1f to 0f, 1.5f to 1f, 0f / 0f to 0f, Float.POSITIVE_INFINITY to 1f)) {
            progress = given
            waitForIdle()
            onNodeWithContentDescription("Upload").assertRangeInfoEquals(ProgressBarRangeInfo(reported, 0f..1f))
        }
    }

    @Test
    fun fillsTheMatchingShareInLightAndDark() {
        for (colors in listOf(KuiThemeDefaults.lightColors, KuiThemeDefaults.darkColors)) runComposeUiTest {
            progress = 0f
            setProgress(colors)
            val track = colors.primary.copy(alpha = 0.2f).compositeOver(colors.background)
            assertEquals(0, bar().filled(colors.primary))
            assertTrue(bar()[100].isCloseTo(track))
            assertTrue(contrast(colors.primary, track) >= 3f)
            assertTrue(contrast(track, colors.background) >= 1.4f, "empty track is too faint")

            progress = 0.25f
            waitForIdle()
            assertTrue(bar().filled(colors.primary) in 48..50, "filled ${bar().filled(colors.primary)}")
            assertTrue(bar()[60].isCloseTo(track))

            progress = 1f
            waitForIdle()
            assertTrue(bar().filled(colors.primary) >= 198)
        }
    }

    @Test
    fun growsFromTheRightInRightToLeftLayouts() = runComposeUiTest {
        progress = 0.25f
        setProgress(direction = LayoutDirection.Rtl)
        val primary = KuiThemeDefaults.lightColors.primary
        assertTrue(bar()[190].isCloseTo(primary))
        assertTrue(!bar()[10].isCloseTo(primary))
    }

    @Test
    fun animatesTheBarButReportsTheNewValueAtOnce() = runComposeUiTest {
        progress = 0f
        setProgress(motion = KuiMotion(fastMillis = 0, baseMillis = 400))
        waitForIdle()
        mainClock.autoAdvance = false
        progress = 1f
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithContentDescription("Upload").assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))
        mainClock.advanceTimeBy(150)
        val primary = KuiThemeDefaults.lightColors.primary
        assertTrue(bar().filled(primary) in 20..190, "filled ${bar().filled(primary)}")
        mainClock.advanceTimeBy(400)
        assertTrue(bar().filled(primary) >= 198)
    }

    @Test
    fun jumpsWithoutMotion() = runComposeUiTest {
        progress = 0f
        setProgress()
        waitForIdle()
        mainClock.autoAdvance = false
        progress = 1f
        repeat(3) { mainClock.advanceTimeByFrame() }
        assertTrue(bar().filled(KuiThemeDefaults.lightColors.primary) >= 198)
    }
}
