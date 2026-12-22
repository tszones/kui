package dev.kui.components.button

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiTypography
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiButtonTest {

    @Test
    fun anIconStandsNextToTheLabel() = runComposeUiTest {
        var loading by mutableStateOf(false)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiButton(onClick = {}, loading = loading) {
                    Box(Modifier.size(16.dp).testTag("icon"))
                    KuiButtonText("Download", Modifier.testTag("label"))
                }
            }
        }
        for (state in listOf(false, true)) {
            loading = state
            waitForIdle()
            val icon = onNodeWithTag("icon", useUnmergedTree = true).getUnclippedBoundsInRoot()
            val label = onNodeWithTag("label", useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertEquals(8f, (label.left - icon.right).value, 0.5f)
            assertEquals((icon.top + icon.bottom).value, (label.top + label.bottom).value, 2f)
        }
    }

    @Test
    fun composesAllVariantsAndSizes() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiButtonVariant.entries.forEach { variant ->
                    KuiButton(onClick = {}, variant = variant) {
                        KuiButtonText("${variant.name}-variant")
                    }
                }
                KuiButtonSize.entries.forEach { size ->
                    KuiButton(onClick = {}, size = size) {
                        KuiButtonText("${size.name}-size")
                    }
                }
            }
        }
        runOnIdle {
            KuiButtonVariant.entries.forEach { variant ->
                onNodeWithText("${variant.name}-variant").assertExists()
            }
            KuiButtonSize.entries.forEach { size ->
                onNodeWithText("${size.name}-size").assertExists()
            }
        }
    }

    @Test
    fun clickCallsOnClickWhenEnabled() = runComposeUiTest {
        var clicks by mutableStateOf(0)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiButton(onClick = { clicks += 1 }) {
                    KuiButtonText("Click me")
                }
            }
        }
        onNodeWithText("Click me").performClick()
        runOnIdle {
            assertEquals(1, clicks)
        }
    }

    @Test
    fun disabledAndLoadingButtonsDoNotAcceptClicks() = runComposeUiTest {
        var clicks by mutableStateOf(0)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiButton(onClick = { clicks += 1 }, enabled = false) {
                    KuiButtonText("Disabled")
                }
                KuiButton(onClick = { clicks += 1 }, loading = true) {
                    KuiButtonText("Saving")
                }
            }
        }
        onNodeWithText("Disabled").performClick()
        onNodeWithText("Saving").performClick()
        runOnIdle {
            assertEquals(0, clicks)
            assertFalse(clicks > 0)
        }
    }

    @Test
    fun oneLineLabelsKeepTheSizeOfTheVariant() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiButton(onClick = {}, size = KuiButtonSize.Small) { KuiButtonText("Small") }
                KuiButton(onClick = {}, size = KuiButtonSize.Medium) { KuiButtonText("Medium") }
                KuiButton(onClick = {}, size = KuiButtonSize.Large) { KuiButtonText("Large") }
            }
        }
        onNodeWithText("Small").assertHeightIsEqualTo(32.dp)
        onNodeWithText("Medium").assertHeightIsEqualTo(36.dp)
        onNodeWithText("Large").assertHeightIsEqualTo(40.dp)
    }

    @Test
    fun labelsOfAllVariantsShareABaseline() = runComposeUiTest {
        // One letter each, so that all of them fit on the screen of a phone without wrapping.
        val labels = KuiButtonVariant.entries.associateWith { ('A' + it.ordinal).toString() }
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Row {
                    labels.forEach { (variant, label) ->
                        KuiButton(onClick = {}, variant = variant) { KuiButtonText(label) }
                    }
                }
            }
        }
        val baselines = labels.mapValues { (_, label) ->
            val top = onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y
            top + labelLayout(label).firstBaseline
        }
        assertEquals(1, baselines.values.toSet().size, "$baselines")
    }

    @Test
    fun wrappedLabelIsNotCutOffAtLargeFontSizes() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                    KuiButtonSize.entries.filter { it != KuiButtonSize.Icon }.forEach { size ->
                        KuiButton(onClick = {}, modifier = Modifier.width(150.dp), size = size) {
                            KuiButtonText("Continue with email, ${size.name}")
                        }
                    }
                }
            }
        }
        KuiButtonSize.entries.filter { it != KuiButtonSize.Icon }.forEach { size ->
            assertFalse(labelLayout("Continue with email, ${size.name}").didOverflowHeight, "$size cuts off its label")
        }
    }

    private fun ComposeUiTest.labelLayout(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single()
    }

    @Test
    fun labelTakesItsFontFromTheLabelToken() = runComposeUiTest {
        val label = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        setContent {
            KuiTheme(KuiAppearance.Light, typography = KuiTypography(label = label)) {
                KuiButton(onClick = {}, size = KuiButtonSize.Small) { KuiButtonText("Save") }
            }
        }
        val style = labelLayout("Save").layoutInput.style
        assertEquals(FontFamily.Monospace, style.fontFamily)
        assertEquals(FontWeight.Bold, style.fontWeight)
        assertEquals(1.sp, style.letterSpacing)
        assertEquals(12.sp, style.fontSize)
    }

    @Test
    fun wrappedLabelIsCenteredWithSpaceAboveAndBelow() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiButton(onClick = {}, modifier = Modifier.width(120.dp).testTag("button")) {
                    KuiButtonText("Continue with your email")
                }
            }
        }
        waitForIdle()
        val layout = labelLayout("Continue with your email")
        assertTrue(layout.lineCount > 1)
        assertEquals(TextAlign.Center, layout.layoutInput.style.textAlign)
        val button = onNodeWithTag("button").fetchSemanticsNode().size.height
        assertEquals(with(density) { 4.dp.roundToPx() * 2 }, button - layout.size.height)
    }
}
