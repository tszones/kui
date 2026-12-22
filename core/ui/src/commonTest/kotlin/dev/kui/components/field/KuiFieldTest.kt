package dev.kui.components.field

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.select.KuiSelect
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiFieldTest {

    @Test
    fun namesTheControlOnce() = runComposeUiTest {
        var email by mutableStateOf("")
        setContent {
            KuiTheme {
                KuiField("Email", description = "Only to sign you in.") { field ->
                    KuiInput(value = email, onValueChange = { email = it }, modifier = field)
                }
            }
        }
        onNode(hasSetTextAction()).performTextInput("a@b.c")
        assertEquals("a@b.c", email)
        onNodeWithContentDescription("Email").assertExists()
        onNodeWithText("Only to sign you in.").assertExists()
        // The label is drawn, and hidden from a screen reader.
        val label = onNodeWithText("Email").fetchSemanticsNode().config
        assertTrue(SemanticsProperties.HideFromAccessibility in label)
    }

    @Test
    fun theErrorIsShownAndBelongsToTheControl() = runComposeUiTest {
        var error by mutableStateOf<String?>(null)
        setContent {
            KuiTheme {
                KuiField("Passcode", error = error) { field ->
                    KuiPasswordInput("12", onValueChange = {}, modifier = field, isError = error != null)
                }
            }
        }
        val control = onNodeWithContentDescription("Passcode")
        assertEquals(null, control.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error))
        error = "At least 4 digits"
        waitForIdle()
        // And not "Invalid input", which the control has for a missing description.
        assertEquals("At least 4 digits", control.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error))
        onNodeWithText("At least 4 digits").assertExists()
    }

    @Test
    fun aClickOnTheLabelMovesFocusToTheControl() = runComposeUiTest {
        setContent {
            KuiTheme {
                KuiField("Email") { field -> KuiInput("", onValueChange = {}, modifier = field.testTag("input")) }
            }
        }
        onNodeWithTag("input").assertIsNotFocused()
        onNodeWithText("Email").performClick()
        onNodeWithTag("input").assertIsFocused()
    }

    @Test
    fun aDisabledControlStaysOutOfFocus() = runComposeUiTest {
        setContent {
            KuiTheme {
                KuiField("Email", enabled = false) { field ->
                    KuiInput("", onValueChange = {}, modifier = field.testTag("input"), enabled = false)
                }
            }
        }
        onNodeWithText("Email").performClick()
        onNodeWithTag("input").assertIsNotFocused()
    }

    @Test
    fun namesASelect() = runComposeUiTest {
        setContent {
            KuiTheme {
                KuiField("Fruit", error = "Pick one") { field ->
                    KuiSelect<String>(value = null, onValueChange = {}, modifier = field, isError = true) {
                        item("apple", "Apple")
                    }
                }
            }
        }
        val select = onNodeWithContentDescription("Fruit").fetchSemanticsNode().config
        assertEquals("Pick one", select.getOrNull(SemanticsProperties.Error))
    }
}
