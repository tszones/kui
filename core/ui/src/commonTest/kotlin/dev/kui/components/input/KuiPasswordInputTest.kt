package dev.kui.components.input

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.KeyboardType
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiPasswordInputTest {

    /** The text that is actually laid out and drawn. */
    private fun ComposeUiTest.drawnText(): String {
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithTag("password").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout ->
            check(getLayout(layouts))
        }
        return layouts.single().layoutInput.text.text
    }

    @Test
    fun drawsMaskAndReportsRealText() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiPasswordInput(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("password"),
                    placeholder = "Password",
                )
            }
        }
        onNodeWithText("Password").assertExists()
        onNodeWithTag("password").performTextInput("secret")
        waitForIdle()
        assertEquals("secret", value)
        assertEquals("••••••", drawnText())
        onNodeWithTag("password")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CopyText))
        onNodeWithText("Password").assertDoesNotExist()
    }

    @Test
    fun rejectedEditIsReverted() = runComposeUiTest {
        var value by mutableStateOf("1234")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiPasswordInput(
                    value = value,
                    onValueChange = { if (it.length <= 4) value = it },
                    modifier = Modifier.testTag("password"),
                )
            }
        }
        onNodeWithTag("password").performTextInput("5")
        waitForIdle()
        assertEquals("1234", value)
        assertEquals("••••", drawnText())
    }

    @Test
    fun obfuscationModeCanRevealTheText() = runComposeUiTest {
        var mode by mutableStateOf(TextObfuscationMode.Hidden)
        val state = TextFieldState("secret")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiPasswordInput(
                    state = state,
                    modifier = Modifier.testTag("password"),
                    textObfuscationMode = mode,
                )
            }
        }
        assertEquals("••••••", drawnText())
        mode = TextObfuscationMode.Visible
        waitForIdle()
        assertEquals("secret", drawnText())
        mode = TextObfuscationMode.Hidden
        waitForIdle()
        assertEquals("••••••", drawnText())
    }

    @Test
    fun errorIsExposed() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiPasswordInput(
                    value = "x",
                    onValueChange = {},
                    modifier = Modifier.testTag("password"),
                    isError = true,
                    errorDescription = "Too short",
                )
            }
        }
        val config = onNodeWithTag("password").fetchSemanticsNode().config
        assertEquals("Too short", config.getOrNull(SemanticsProperties.Error))
    }

    @Test
    fun defaultKeyboardIsASecurePasswordKeyboard() {
        assertEquals(KeyboardType.Password, KuiPasswordKeyboardOptions.keyboardType)
        assertEquals(false, KuiPasswordKeyboardOptions.autoCorrectEnabled)
    }
}
