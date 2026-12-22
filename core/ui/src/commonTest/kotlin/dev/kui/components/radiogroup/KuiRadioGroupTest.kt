package dev.kui.components.radiogroup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiRadioGroupTest {

    @Test
    fun selectingSecondOptionReplacesFirst() = runComposeUiTest {
        var selected by mutableStateOf("A")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiRadioGroup {
                    KuiRadioButton(
                        selected = selected == "A",
                        onClick = { selected = "A" },
                        modifier = Modifier.testTag("option-a"),
                    )
                    KuiRadioButton(
                        selected = selected == "B",
                        onClick = { selected = "B" },
                        modifier = Modifier.testTag("option-b"),
                    )
                }
            }
        }
        onNodeWithTag("option-b").performClick()
        runOnIdle {
            assertEquals("B", selected)
        }
    }

    @Test
    fun disabledOptionIgnoresClicks() = runComposeUiTest {
        var selected by mutableStateOf("A")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiRadioGroup {
                    KuiRadioButton(
                        selected = selected == "A",
                        onClick = { selected = "A" },
                        modifier = Modifier.testTag("option-a"),
                    )
                    KuiRadioButton(
                        selected = selected == "B",
                        onClick = { selected = "B" },
                        modifier = Modifier.testTag("option-b"),
                        enabled = false,
                    )
                }
            }
        }
        onNodeWithTag("option-b").performClick()
        runOnIdle {
            assertEquals("A", selected)
        }
    }
}
