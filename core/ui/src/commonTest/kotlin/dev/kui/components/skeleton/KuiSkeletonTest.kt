package dev.kui.components.skeleton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiSkeletonTest {

    private fun ComposeUiTest.setSkeleton(
        colors: KuiColors = KuiThemeDefaults.lightColors,
        surface: Color = colors.background,
        motion: KuiMotion = KuiMotion.Default,
        circle: Boolean = false,
    ) {
        mainClock.autoAdvance = false
        setContent {
            KuiTheme(colors = colors, motion = motion) {
                Box(Modifier.testTag("surface").background(surface)) {
                    val modifier = Modifier.testTag("skeleton").size(40.dp)
                    if (circle) KuiSkeleton(modifier, shape = CircleShape) else KuiSkeleton(modifier)
                }
            }
        }
        mainClock.advanceTimeByFrame()
    }

    private fun ComposeUiTest.pixel(x: Int, y: Int) = onNodeWithTag("surface").drawnColors()[y][x]

    @Test
    fun takesTheCallersSizeAndHasNothingToAnnounce() = runComposeUiTest {
        setSkeleton()
        val node = onNodeWithTag("skeleton").assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp)
        val config = node.fetchSemanticsNode().config
        // Compose adds Shape and BackgroundColor to every background; they are never announced.
        assertEquals(emptySet(), config.map { it.key.name }.toSet() - setOf("TestTag", "Shape", "BackgroundColor"))
        assertFalse(config.isMergingSemanticsOfDescendants)
    }

    private fun KuiColors.fill(opacity: Float): Color =
        mutedForeground.copy(alpha = 0.25f * opacity).compositeOver(background)

    @Test
    fun followsTheShape() {
        // 5dp in from the corner is inside an 8dp radius and outside a circle.
        runComposeUiTest {
            setSkeleton()
            assertTrue(pixel(4, 4).isCloseTo(KuiThemeDefaults.lightColors.fill(1f)))
            assertTrue(pixel(0, 0).isCloseTo(Color.White))
        }
        runComposeUiTest {
            setSkeleton(circle = true)
            assertTrue(pixel(4, 4).isCloseTo(Color.White))
        }
    }

    @Test
    fun fadesToHalfOpacityAndBack() = runComposeUiTest {
        val colors = KuiThemeDefaults.darkColors
        setSkeleton(colors)
        assertTrue(pixel(20, 20).isCloseTo(colors.fill(1f)))
        mainClock.advanceTimeBy(1000)
        assertTrue(pixel(20, 20).isCloseTo(colors.fill(0.5f)))
        mainClock.advanceTimeBy(1000)
        assertTrue(pixel(20, 20).isCloseTo(colors.fill(1f)))
    }

    @Test
    fun staysStillWithoutMotion() = runComposeUiTest {
        setSkeleton(motion = KuiMotion(fastMillis = 0, baseMillis = 0))
        mainClock.advanceTimeBy(1000)
        assertTrue(pixel(20, 20).isCloseTo(KuiThemeDefaults.lightColors.fill(1f)))
    }

    @Test
    fun isVisibleOnBackgroundAndCard() {
        for (colors in listOf(KuiThemeDefaults.lightColors, KuiThemeDefaults.darkColors)) {
            for (surface in listOf(colors.background, colors.card)) runComposeUiTest {
                setSkeleton(colors, surface)
                val ratio = contrast(pixel(20, 20), surface)
                assertTrue(ratio >= 1.25f, "contrast $ratio")
            }
        }
    }
}
