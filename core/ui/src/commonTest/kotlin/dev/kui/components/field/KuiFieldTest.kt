package dev.kui.components.field

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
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
        waitForIdle()
        assertEquals("a@b.c", email)
        // With the description, as a screen reader reads both when the focus arrives.
        onNodeWithContentDescription("Email, Only to sign you in.").assertExists()
        // The texts are drawn, and hidden from a screen reader.
        for (text in listOf("Email", "Only to sign you in.")) {
            val config = onNodeWithText(text).fetchSemanticsNode().config
            assertTrue(SemanticsProperties.HideFromAccessibility in config, text)
        }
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
        val message = onNodeWithText("At least 4 digits").fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, message.getOrNull(SemanticsProperties.LiveRegion))
    }

    @Test
    fun aRequiredFieldIsMarkedAndSaysSo() = runComposeUiTest {
        setContent {
            KuiTheme {
                KuiField("Email", required = true, requiredDescription = "Pflichtfeld") { field ->
                    KuiInput("", onValueChange = {}, modifier = field)
                }
            }
        }
        onNodeWithContentDescription("Email, Pflichtfeld").assertExists()
        onNodeWithText("*", substring = true).performClick()
        onNodeWithContentDescription("Email, Pflichtfeld").assertIsFocused()
    }

    @Test
    fun namesACheckbox() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            KuiTheme {
                KuiField("Newsletter", description = "Once a month.", error = "Choose one") { field ->
                    KuiCheckbox(checked, onCheckedChange = { checked = it }, modifier = field)
                }
            }
        }
        val control = onNodeWithContentDescription("Newsletter, Once a month.")
        control.performClick()
        waitForIdle()
        assertTrue(checked)
        assertEquals("Choose one", control.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error))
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
                    KuiInput("", onValueChange = {}, modifier = field, enabled = false)
                }
            }
        }
        onNodeWithText("Email").performClick()
        // Compose before 1.11 has no focus state on a disabled input, so there is no `false` to look for.
        onNode(isFocused()).assertDoesNotExist()
    }
}
