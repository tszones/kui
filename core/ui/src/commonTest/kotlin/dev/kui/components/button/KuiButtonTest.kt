package dev.kui.components.button

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class KuiButtonTest {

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
            val layouts = mutableListOf<TextLayoutResult>()
            onNodeWithText("Continue with email, ${size.name}", useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertFalse(layouts.single().didOverflowHeight, "$size cuts off its label")
        }
    }
}
