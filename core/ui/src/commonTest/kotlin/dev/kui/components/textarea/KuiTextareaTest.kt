package dev.kui.components.textarea

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiTextareaTest {

    @Test
    fun rendersValueAndPlaceholderOnlyWhenEmpty() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(
                    value = "",
                    onValueChange = {},
                    modifier = Modifier.testTag("empty"),
                    placeholder = "Notes",
                )
                KuiTextarea(
                    value = "Line one",
                    onValueChange = {},
                    modifier = Modifier.testTag("filled"),
                    placeholder = "Hidden notes",
                )
            }
        }
        runOnIdle {
            onNodeWithText("Notes").assertExists()
            onNodeWithText("Line one").assertExists()
            onNodeWithText("Hidden notes").assertDoesNotExist()
        }
    }

    @Test
    fun textInputCallsOnValueChange() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("textarea"),
                )
            }
        }
        onNodeWithTag("textarea").onChild().performTextInput("multi line")
        runOnIdle {
            assertEquals("multi line", value)
        }
    }

    @Test
    fun disabledAndReadOnlyDoNotAcceptInput() = runComposeUiTest {
        var value by mutableStateOf("fixed")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("disabled"),
                    enabled = false,
                )
                KuiTextarea(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("readonly"),
                    readOnly = true,
                )
            }
        }
        onNodeWithTag("disabled").onChild().assertIsNotEnabled()
        onNodeWithTag("readonly").onChild().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
        runOnIdle {
            assertEquals("fixed", value)
        }
    }
}
