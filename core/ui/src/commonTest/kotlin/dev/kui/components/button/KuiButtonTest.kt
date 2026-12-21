package dev.kui.components.button

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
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
}
