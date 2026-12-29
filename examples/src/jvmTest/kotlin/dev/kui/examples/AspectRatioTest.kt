package dev.kui.examples

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.theme.KuiTheme
import dev.kui.usage.VideoFrame
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AspectRatioTest {
    @Test
    fun theUsageReservesSpaceBeforeContentLoads() = runComposeUiTest {
        setContent {
            Box(Modifier.size(320.dp)) {
                VideoFrame { Box(Modifier.fillMaxSize().testTag("frame")) }
            }
        }
        onNodeWithTag("frame").assertWidthIsEqualTo(320.dp).assertHeightIsEqualTo(180.dp)
    }

    @Test
    fun theShorterDimensionLimitsTheFrame() = runComposeUiTest {
        var ratio by mutableFloatStateOf(16f / 9f)
        setContent {
            Box(Modifier.size(240.dp, 144.dp)) {
                Box(Modifier.aspectRatio(ratio).testTag("frame"))
            }
        }
        val frame = onNodeWithTag("frame")
        frame.assertWidthIsEqualTo(240.dp).assertHeightIsEqualTo(135.dp)
        ratio = 1f
        frame.assertWidthIsEqualTo(144.dp).assertHeightIsEqualTo(144.dp)
        ratio = 3f / 4f
        frame.assertWidthIsEqualTo(108.dp).assertHeightIsEqualTo(144.dp)
    }

    @Test
    fun theExampleCyclesThroughAllThreeFormats() = runComposeUiTest {
        setContent { KuiTheme { AspectRatioExample() } }
        for (label in listOf("1:1", "3:4", "16:9")) {
            onNodeWithText("Change ratio").performClick()
            onNodeWithText(label).assertExists()
        }
    }
}
