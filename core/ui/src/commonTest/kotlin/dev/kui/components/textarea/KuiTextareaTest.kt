package dev.kui.components.textarea

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import dev.kui.components.input.KuiInput
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiTextareaTest {

    @Test
    fun placeholderShowsOnlyWhileEmpty() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(value = value, onValueChange = { value = it }, placeholder = "Notes")
            }
        }
        onNodeWithText("Notes").assertExists()
        value = "Line one"
        onNodeWithText("Notes").assertDoesNotExist()
        onNodeWithText("Line one").assertExists()
    }

    @Test
    fun enterInsertsALineBreakAtTheCursor() = runComposeUiTest {
        var value by mutableStateOf("onetwo")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(value, { value = it }, Modifier.testTag("textarea"))
            }
        }
        onNodeWithTag("textarea").performTextInputSelection(TextRange(3))
        onNodeWithTag("textarea").requestFocus()
        onNodeWithTag("textarea").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals("one\ntwo", value)
        val config = onNodeWithTag("textarea").fetchSemanticsNode().config
        assertEquals(TextRange(4), config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun rejectedEditIsReverted() = runComposeUiTest {
        var value by mutableStateOf("a")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(
                    value = value,
                    onValueChange = { if ('\n' !in it) value = it },
                    modifier = Modifier.testTag("textarea"),
                )
            }
        }
        onNodeWithTag("textarea").performTextInput("b\nc")
        waitForIdle()
        val config = onNodeWithTag("textarea").fetchSemanticsNode().config
        assertEquals("a", config[SemanticsProperties.EditableText].text)
    }

    @Test
    fun stateOverloadEditsState() = runComposeUiTest {
        val state = TextFieldState()
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(state = state, modifier = Modifier.testTag("textarea"))
            }
        }
        onNodeWithTag("textarea").performTextInput("a\nb")
        runOnIdle { assertEquals("a\nb", state.text.toString()) }
    }

    @Test
    fun tabMovesFocusInsteadOfInsertingATab() = runComposeUiTest {
        var value by mutableStateOf("text")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Column {
                    KuiInput("", {}, Modifier.testTag("before"))
                    KuiTextarea(value, { value = it }, Modifier.testTag("textarea"))
                    KuiInput("", {}, Modifier.testTag("after"))
                }
            }
        }
        onNodeWithTag("before").requestFocus()
        onNodeWithTag("before").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("textarea").assertIsFocused()
        onNodeWithTag("textarea").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("after").assertIsFocused()
        onNodeWithTag("after").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        onNodeWithTag("textarea").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        onNodeWithTag("before").assertIsFocused()
        assertEquals("text", value)
    }

    @Test
    fun heightGrowsFromMinLinesToMaxLines() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiTextarea(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("textarea"),
                    minLines = 2,
                    maxLines = 4,
                )
            }
        }
        fun height() = onNodeWithTag("textarea").fetchSemanticsNode().size.height
        val two = height()
        value = "1\n2\n3"
        waitForIdle()
        val three = height()
        value = "1\n2\n3\n4"
        waitForIdle()
        val four = height()
        value = "1\n2\n3\n4\n5\n6"
        waitForIdle()
        assertTrue(two < three && three < four, "$two < $three < $four")
        assertEquals(four, height())
    }

    @Test
    fun disabledReadOnlyAndErrorSemantics() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Column {
                    KuiTextarea("a", {}, Modifier.testTag("disabled"), enabled = false)
                    KuiTextarea("b", {}, Modifier.testTag("readonly"), readOnly = true)
                    KuiTextarea(
                        value = "c",
                        onValueChange = {},
                        modifier = Modifier.testTag("error"),
                        isError = true,
                        errorDescription = "Too long",
                    )
                }
            }
        }
        onNodeWithTag("disabled").assertIsNotEnabled()
        onNodeWithTag("readonly").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
        onNodeWithTag("error")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Too long"))
    }
}
