package dev.kui.components.switch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiSwitchTest {

    @Test
    fun clickTogglesFromOffToOn() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiSwitch(
                    checked = checked,
                    onCheckedChange = { checked = it },
                    modifier = Modifier.testTag("switch"),
                )
            }
        }
        onNodeWithTag("switch").performClick()
        runOnIdle {
            assertTrue(checked)
        }
        onNodeWithTag("switch").performClick()
        runOnIdle {
            assertFalse(checked)
        }
    }

    @Test
    fun disabledIgnoresClicks() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiSwitch(
                    checked = checked,
                    onCheckedChange = { checked = it },
                    modifier = Modifier.testTag("switch"),
                    enabled = false,
                )
            }
        }
        onNodeWithTag("switch").performClick()
        runOnIdle {
            assertFalse(checked)
        }
    }

    @Test
    fun nullCallbackIsNotClickable() = runComposeUiTest {
        var clicks = 0
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiSwitch(
                    checked = false,
                    onCheckedChange = null,
                    modifier = Modifier.testTag("switch"),
                )
            }
        }
        onNodeWithTag("switch").assertHasNoClickAction()
        onNodeWithTag("switch").performClick()
        runOnIdle {
            assertEquals(0, clicks)
        }
    }
}
