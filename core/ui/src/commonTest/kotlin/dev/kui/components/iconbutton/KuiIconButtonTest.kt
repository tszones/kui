package dev.kui.components.iconbutton

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiIconButtonTest {

    @Test
    fun composesAllVariantsAndSizes() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiIconButtonVariant.entries.forEach { variant ->
                    KuiIconButton(
                        contentDescription = "${variant.name} action",
                        onClick = {},
                        variant = variant,
                    ) {
                        BasicText("${variant.name[0]}")
                    }
                }
                KuiIconButtonSize.entries.forEach { size ->
                    KuiIconButton(
                        contentDescription = "${size.name} action",
                        onClick = {},
                        size = size,
                    ) {
                        BasicText("+")
                    }
                }
            }
        }
        runOnIdle {
            KuiIconButtonVariant.entries.forEach { variant ->
                onNodeWithContentDescription("${variant.name} action").assertExists()
            }
            KuiIconButtonSize.entries.forEach { size ->
                onNodeWithContentDescription("${size.name} action").assertExists()
            }
        }
    }

    @Test
    fun clickCallsOnClickWhenEnabled() = runComposeUiTest {
        var clicks by mutableStateOf(0)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiIconButton(
                    contentDescription = "Add item",
                    onClick = { clicks += 1 },
                ) {
                    BasicText("+")
                }
            }
        }
        onNodeWithContentDescription("Add item").performClick()
        runOnIdle {
            assertEquals(1, clicks)
        }
    }

    @Test
    fun disabledAndLoadingButtonsDoNotAcceptClicks() = runComposeUiTest {
        var clicks by mutableStateOf(0)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiIconButton(
                    contentDescription = "Disabled action",
                    onClick = { clicks += 1 },
                    enabled = false,
                ) {
                    BasicText("x")
                }
                KuiIconButton(
                    contentDescription = "Loading action",
                    onClick = { clicks += 1 },
                    loading = true,
                ) {
                    BasicText("s")
                }
            }
        }
        onNodeWithContentDescription("Disabled action").performClick()
        onNodeWithContentDescription("Loading action").performClick()
        runOnIdle {
            assertEquals(0, clicks)
        }
    }
}
