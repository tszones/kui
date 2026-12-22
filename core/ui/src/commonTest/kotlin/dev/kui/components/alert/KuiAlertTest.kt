package dev.kui.components.alert

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.drawnColors
import dev.kui.isCloseTo
import dev.kui.theme.KuiColors
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiTypography
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiAlertTest {

    private fun isLiveRegion(mode: LiveRegionMode) =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, mode)

    @Test
    fun isReadAsOnePoliteLiveRegion() = runComposeUiTest {
        setContent {
            KuiTheme {
                KuiAlertVariant.entries.forEach { variant ->
                    KuiAlert(Modifier.testTag(variant.name), variant = variant) {
                        KuiAlertTitle("Payment failed")
                        KuiAlertDescription("Update your card.")
                    }
                }
            }
        }
        KuiAlertVariant.entries.forEach { variant ->
            onNodeWithTag(variant.name)
                .assertTextEquals("Payment failed", "Update your card.")
                .assert(isLiveRegion(LiveRegionMode.Polite))
        }
    }

    @Test
    fun callerCanMakeItAssertive() = runComposeUiTest {
        setContent {
            KuiTheme {
                KuiAlert(Modifier.testTag("alert").semantics { liveRegion = LiveRegionMode.Assertive }) {
                    KuiAlertTitle("Connection lost")
                }
            }
        }
        onNodeWithTag("alert").assert(isLiveRegion(LiveRegionMode.Assertive))
    }

    @Test
    fun actionsInsideStaySeparate() = runComposeUiTest {
        var clicks by mutableStateOf(0)
        setContent {
            KuiTheme {
                KuiAlert(Modifier.testTag("alert")) {
                    KuiAlertTitle("Payment failed")
                    KuiButton(onClick = { clicks += 1 }) { KuiButtonText("Retry") }
                }
            }
        }
        onNodeWithText("Retry").performClick()
        onNodeWithTag("alert").assertTextEquals("Payment failed")
        runOnIdle { assertEquals(1, clicks) }
    }

    private fun ComposeUiTest.setAlert(
        colors: KuiColors,
        variant: KuiAlertVariant,
        typography: KuiTypography = KuiTypography.Default,
    ) = setContent {
        KuiTheme(colors = colors, typography = typography) {
            Box(Modifier.width(320.dp).background(colors.background)) {
                KuiAlert(
                    modifier = Modifier.testTag("alert"),
                    variant = variant,
                    icon = {
                        Box(Modifier.testTag("icon").size(16.dp).background(LocalKuiAlertContentColor.current))
                    },
                ) {
                    KuiAlertTitle("Title", Modifier.testTag("title"))
                    KuiAlertDescription("Description", Modifier.testTag("description"))
                }
            }
        }
    }

    @Test
    fun variantsColorBorderIconAndTitle() {
        for (colors in listOf(neutralLightColors(), neutralDarkColors())) {
            for ((variant, content, border) in listOf(
                Triple(KuiAlertVariant.Default, colors.cardForeground, colors.border),
                Triple(KuiAlertVariant.Destructive, colors.destructive, colors.destructive),
            )) runComposeUiTest {
                setAlert(colors, variant)
                val rows = onNodeWithTag("alert").drawnColors()
                assertTrue(rows[rows.size / 2][0].isCloseTo(border), "border is ${rows[rows.size / 2][0]}")
                assertTrue(rows[rows.size / 2][5].isCloseTo(colors.card))
                fun draws(tag: String, color: Color) =
                    onNodeWithTag(tag, useUnmergedTree = true).drawnColors().flatten().any { it.isCloseTo(color) }
                assertTrue(draws("icon", content), "$variant icon")
                assertTrue(draws("title", content), "$variant title")
                assertTrue(draws("description", colors.mutedForeground), "$variant description")
            }
        }
    }

    @Test
    fun fillsTheWidth() = runComposeUiTest {
        setAlert(neutralLightColors(), KuiAlertVariant.Default)
        onNodeWithTag("alert").assertWidthIsEqualTo(320.dp)
        val icon = onNodeWithTag("icon", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val title = onNodeWithTag("title", useUnmergedTree = true).getUnclippedBoundsInRoot()
        // Sizes are rounded to whole pixels, which is not a whole number of dp on every screen.
        assertEquals(16f, icon.left.value, 0.5f)
        assertEquals(12f, (title.left - icon.right).value, 0.5f)
    }

    /** The title is trimmed to the height of its font, so the line height alone says nothing about its center. */
    @Test
    fun centersTheIconOnTheTitleWhateverTheFontHeight() {
        for (lineHeight in listOf(TextUnit.Unspecified, 20.sp, 40.sp)) runComposeUiTest {
            val label = KuiTypography.Default.label.copy(fontSize = 20.sp, lineHeight = lineHeight)
            setAlert(neutralLightColors(), KuiAlertVariant.Default, KuiTypography(label = label))
            val icon = onNodeWithTag("icon", useUnmergedTree = true).getUnclippedBoundsInRoot()
            val title = onNodeWithTag("title", useUnmergedTree = true).getUnclippedBoundsInRoot()
            val offset = (icon.top + icon.bottom - title.top - title.bottom).value / 2
            assertTrue(abs(offset) <= 1f, "with line height $lineHeight the icon is ${offset}dp off the title center")
        }
    }
}
