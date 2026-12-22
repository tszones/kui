package dev.kui.components.input

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.Modifier
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiInputTest {

    @Test
    fun rendersValueAndPlaceholderOnlyWhenEmpty() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = "",
                    onValueChange = {},
                    modifier = Modifier.testTag("empty"),
                    placeholder = "Email",
                )
                KuiInput(
                    value = "a@b.com",
                    onValueChange = {},
                    modifier = Modifier.testTag("filled"),
                    placeholder = "Other placeholder",
                )
            }
        }
        runOnIdle {
            onNodeWithText("Email").assertExists()
            onNodeWithText("a@b.com").assertExists()
            onNodeWithText("Other placeholder").assertDoesNotExist()
        }
    }

    @Test
    fun textInputCallsOnValueChange() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("input"),
                )
            }
        }
        onNodeWithTag("input").onChild().performTextInput("hello")
        runOnIdle {
            assertEquals("hello", value)
        }
    }

    @Test
    fun disabledAndReadOnlyDoNotAcceptInput() = runComposeUiTest {
        var value by mutableStateOf("fixed")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("disabled"),
                    enabled = false,
                )
                KuiInput(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("readonly"),
                    readOnly = true,
                )
            }
        }
        runOnIdle {
            onNodeWithTag("disabled").assertExists()
            onNodeWithTag("readonly").assertExists()
        }
        onNodeWithTag("disabled").onChild().assertIsNotEnabled()
        onNodeWithTag("readonly").onChild().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
        runOnIdle {
            assertEquals("fixed", value)
        }
    }

    @Test
    fun errorStateStillRendersValue() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark) {
                KuiInput(
                    value = "bad",
                    onValueChange = {},
                    modifier = Modifier.testTag("error"),
                    isError = true,
                )
            }
        }
        onNodeWithTag("error").assertExists()
        onNodeWithText("bad").assertExists()
    }
}
