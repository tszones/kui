package dev.kui.examples

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.examples.preview.PreviewWindow
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTypography
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the site shows while an example is a picture and after it starts running. */
@OptIn(ExperimentalTestApi::class)
class PreviewWindowTest {
    /**
     * At 320px the article padding leaves a 288px card, 286px inside its border, while the narrowest picture is 320px wide
     * (288dp example and 32dp padding). The running example has to keep the picture's layout, not shrink below it.
     */
    @Test
    fun aNarrowPreviewKeepsTheWidthOfItsPicture() = runComposeUiTest {
        setContent {
            PreviewWindow(
                Example("Probe") { Box(Modifier.fillMaxWidth().height(20.dp).testTag("probe")) },
                KuiAppearance.Light,
                KuiTypography.Default,
                Modifier.requiredSize(286.dp, 200.dp),
                motion = KuiMotion(0, 0),
            )
        }
        onNodeWithTag("probe").assertIsDisplayed().assertWidthIsEqualTo(288.dp)
    }

    @Test
    fun aNarrowCarouselStillTakesATouchAtTheOuterEdgeOfTheNextButton() = runComposeUiTest {
        setContent {
            PreviewWindow(
                Example("CarouselExample") { CarouselExample() },
                KuiAppearance.Light,
                KuiTypography.Default,
                Modifier.requiredSize(286.dp, 360.dp).testTag("preview"),
                motion = KuiMotion(0, 0),
            )
        }
        val next = onNodeWithContentDescription("Next slide").assertIsDisplayed()
        val bounds = next.getUnclippedBoundsInRoot()
        // The picture puts the button 235..283dp from the left of the 286dp preview.
        assertEquals(235f, bounds.left.value, 0.5f)
        assertEquals(283f, bounds.right.value, 0.5f)
        val y = (bounds.top + bounds.bottom).value / 2f
        // x=279 in the preview is x=296 in a 320px viewport, where the original bug did not advance.
        onNodeWithTag("preview").performTouchInput { click(Offset(279.dp.toPx(), y.dp.toPx())) }
        waitForIdle()
        onNodeWithText("Saturday").assertIsDisplayed()
        // Just outside the button on the same side of the preview does not advance again.
        onNodeWithTag("preview").performTouchInput { click(Offset(284.dp.toPx(), y.dp.toPx())) }
        waitForIdle()
        onNodeWithText("Saturday").assertIsDisplayed()
    }
}
