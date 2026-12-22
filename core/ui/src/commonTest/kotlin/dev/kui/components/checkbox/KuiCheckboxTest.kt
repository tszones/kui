package dev.kui.components.checkbox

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
class KuiCheckboxTest {

    @Test
    fun clickTogglesFromOffToOn() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCheckbox(
                    checked = checked,
                    onCheckedChange = { checked = it },
                    modifier = Modifier.testTag("checkbox"),
                )
            }
        }
        onNodeWithTag("checkbox").performClick()
        runOnIdle {
            assertTrue(checked)
        }
        onNodeWithTag("checkbox").performClick()
        runOnIdle {
            assertFalse(checked)
        }
    }

    @Test
    fun disabledIgnoresClicks() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCheckbox(
                    checked = checked,
                    onCheckedChange = { checked = it },
                    modifier = Modifier.testTag("checkbox"),
                    enabled = false,
                )
            }
        }
        onNodeWithTag("checkbox").performClick()
        runOnIdle {
            assertFalse(checked)
        }
    }

    @Test
    fun nullCallbackIsNotClickable() = runComposeUiTest {
        var clicks = 0
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCheckbox(
                    checked = false,
                    onCheckedChange = null,
                    modifier = Modifier.testTag("checkbox"),
                )
            }
        }
        onNodeWithTag("checkbox").assertHasNoClickAction()
        onNodeWithTag("checkbox").performClick()
        runOnIdle {
            assertEquals(0, clicks)
        }
    }
}
