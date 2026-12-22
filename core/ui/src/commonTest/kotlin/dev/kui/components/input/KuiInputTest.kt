package dev.kui.components.input

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import dev.kui.shortcutKey
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiInputTest {

    private fun ComposeUiTest.assertField(text: String, cursor: Int) {
        val config = onNodeWithTag("input").fetchSemanticsNode().config
        assertEquals(text, config[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(cursor), config[SemanticsProperties.TextSelectionRange])
    }

    /** Shows a controlled input whose caller stores `adopt(newText)`; returns reported texts. */
    private fun ComposeUiTest.controlledInput(
        read: () -> String,
        write: (String) -> Unit,
        adopt: (String) -> String = { it },
    ): List<String> {
        val reported = mutableListOf<String>()
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = read(),
                    onValueChange = {
                        reported += it
                        write(adopt(it))
                    },
                    modifier = Modifier.testTag("input"),
                )
            }
        }
        return reported
    }

    @Test
    fun placeholderShowsOnlyWhileEmpty() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(value = value, onValueChange = { value = it }, placeholder = "Email")
            }
        }
        onNodeWithText("Email").assertExists()
        value = "a@b.com"
        onNodeWithText("Email").assertDoesNotExist()
        onNodeWithText("a@b.com").assertExists()
    }

    @Test
    fun typingReportsEachEditOnceAndKeepsCursorAtEnd() = runComposeUiTest {
        var value by mutableStateOf("")
        val reported = controlledInput({ value }, { value = it })
        onNodeWithTag("input").performTextInput("he")
        waitForIdle()
        onNodeWithTag("input").performTextInput("y")
        waitForIdle()
        assertEquals("hey", value)
        assertEquals(listOf("he", "hey"), reported)
        assertField("hey", cursor = 3)
    }

    @Test
    fun typingInTheMiddleKeepsCursorThere() = runComposeUiTest {
        var value by mutableStateOf("held")
        controlledInput({ value }, { value = it })
        onNodeWithTag("input").performTextInputSelection(TextRange(3))
        onNodeWithTag("input").performTextInput("lo wor")
        waitForIdle()
        assertEquals("hello word", value)
        assertField("hello word", cursor = 9)
    }

    @Test
    fun externalReplacementIsShownWithoutBeingReported() = runComposeUiTest {
        var value by mutableStateOf("first")
        val reported = controlledInput({ value }, { value = it })
        onNodeWithTag("input").requestFocus()
        value = "second one"
        waitForIdle()
        assertField("second one", cursor = 10)
        value = ""
        waitForIdle()
        assertField("", cursor = 0)
        assertEquals(emptyList(), reported)
    }

    @Test
    fun externalChangeKeepsCursorInUnchangedText() = runComposeUiTest {
        var value by mutableStateOf("name.com")
        controlledInput({ value }, { value = it })
        onNodeWithTag("input").performTextInputSelection(TextRange(4))
        value = "my name.com"
        waitForIdle()
        assertField("my name.com", cursor = 7)
        value = "my name.com.au"
        waitForIdle()
        assertField("my name.com.au", cursor = 7)
    }

    @Test
    fun rejectedEditIsRevertedWhileFocused() = runComposeUiTest {
        var value by mutableStateOf("111")
        val reported = controlledInput({ value }, { value = it }, adopt = { it.take(3) })
        onNodeWithTag("input").performTextInputSelection(TextRange(1))
        repeat(3) {
            onNodeWithTag("input").performTextInput("1")
            waitForIdle()
            onNodeWithTag("input").assertIsFocused()
            assertField("111", cursor = 1)
        }
        assertEquals(listOf("1111", "1111", "1111"), reported)
    }

    @Test
    fun callerThatNeverUpdatesValueKeepsItsText() = runComposeUiTest {
        val reported = controlledInput({ "fixed" }, {})
        onNodeWithTag("input").performTextInput("!")
        waitForIdle()
        assertField("fixed", cursor = 5)
        assertEquals(listOf("fixed!"), reported)
    }

    @Test
    fun callerCanFilterAndTransform() = runComposeUiTest {
        var value by mutableStateOf("")
        controlledInput({ value }, { value = it }, adopt = { it.filter(Char::isLetter).uppercase() })
        onNodeWithTag("input").performTextInput("ad1")
        waitForIdle()
        assertField("AD", cursor = 2)
        onNodeWithTag("input").performTextInputSelection(TextRange(1))
        onNodeWithTag("input").performTextInput("b2c")
        waitForIdle()
        assertField("ABCD", cursor = 3)
    }

    @Test
    fun editsMadeBeforeTheNextFrameAreNotLost() = runComposeUiTest {
        var value by mutableStateOf("")
        controlledInput({ value }, { value = it }, adopt = { it.uppercase() })
        onNodeWithTag("input").requestFocus()
        mainClock.autoAdvance = false
        "abcdef".forEach { onNodeWithTag("input").performTextInput(it.toString()) }
        mainClock.autoAdvance = true
        waitForIdle()
        assertField("ABCDEF", cursor = 6)
        assertEquals("ABCDEF", value)
    }

    @Test
    fun undoIsReportedAndDoesNotRestoreReplacedText() = runComposeUiTest {
        var value by mutableStateOf("")
        controlledInput({ value }, { value = it })
        onNodeWithTag("input").performTextInput("draft")
        waitForIdle()
        onNodeWithTag("input").performKeyInput { withKeyDown(shortcutKey) { pressKey(Key.Z) } }
        waitForIdle()
        assertEquals("", value)

        onNodeWithTag("input").performTextInput("secret")
        waitForIdle()
        value = ""
        waitForIdle()
        onNodeWithTag("input").performKeyInput { withKeyDown(shortcutKey) { pressKey(Key.Z) } }
        waitForIdle()
        assertField("", cursor = 0)
        assertEquals("", value)
    }

    @Test
    fun stateOverloadEditsAndFollowsState() = runComposeUiTest {
        val state = TextFieldState("ab")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(state = state, modifier = Modifier.testTag("input"), placeholder = "Empty")
            }
        }
        onNodeWithTag("input").performTextInput("c")
        runOnIdle { assertEquals("abc", state.text.toString()) }
        state.edit {
            insert(0, "x")
            placeCursorBeforeCharAt(1)
        }
        waitForIdle()
        assertField("xabc", cursor = 1)
        state.edit { replace(0, length, "") }
        onNodeWithText("Empty").assertExists()
    }

    @Test
    fun transformationsApply() = runComposeUiTest {
        var value by mutableStateOf("")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("input"),
                    inputTransformation = InputTransformation.maxLengthReject(4),
                    outputTransformation = OutputTransformation { if (length > 2) insert(2, "/") },
                )
            }
        }
        onNodeWithTag("input").performTextInput("1226")
        waitForIdle()
        onNodeWithTag("input").performTextInput("9")
        waitForIdle()
        assertEquals("1226", value)
        onNodeWithText("12/26").assertExists()
    }

    @Test
    fun disabledCannotBeFocusedOrEdited() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = "fixed",
                    onValueChange = { error("must not be called") },
                    modifier = Modifier.testTag("input"),
                    enabled = false,
                )
            }
        }
        onNodeWithTag("input").assertIsNotEnabled()
        onNodeWithTag("input").performTouchInput { click() }
        onNodeWithTag("input").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
    }

    @Test
    fun readOnlyCanBeFocusedButIgnoresKeys() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = "fixed",
                    onValueChange = { error("must not be called") },
                    modifier = Modifier.testTag("input"),
                    readOnly = true,
                )
            }
        }
        onNodeWithTag("input").performTouchInput { click() }
        onNodeWithTag("input").assertIsFocused()
        onNodeWithTag("input").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
        onNodeWithTag("input").performKeyInput { pressKey(Key.Backspace) }
        waitForIdle()
        onNodeWithTag("input").assertTextContains("fixed")
    }

    @Test
    fun errorIsExposedOnTheFieldOnlyWhenInvalid() = runComposeUiTest {
        var isError by mutableStateOf(true)
        setContent {
            KuiTheme(appearance = KuiAppearance.Dark) {
                KuiInput(
                    value = "bad",
                    onValueChange = {},
                    modifier = Modifier.testTag("input"),
                    isError = isError,
                    errorDescription = "Enter a valid email",
                )
            }
        }
        onNodeWithTag("input")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Enter a valid email"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText))
        isError = false
        onNodeWithTag("input").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun clickingThePaddingFocusesTheField() = runComposeUiTest {
        controlledInput({ "" }, {})
        onNodeWithTag("input").performTouchInput { click(Offset(3f, 3f)) }
        onNodeWithTag("input").assertIsFocused()
    }

    @Test
    fun keyboardActionSeesTheLatestValue() = runComposeUiTest {
        var value by mutableStateOf("")
        val submitted = mutableListOf<String>()
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiInput(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.testTag("input"),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { submitted += value },
                )
            }
        }
        onNodeWithTag("input").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ImeAction, ImeAction.Search),
        )
        onNodeWithTag("input").requestFocus()
        mainClock.autoAdvance = false
        onNodeWithTag("input").performTextInput("kui")
        onNodeWithTag("input").performImeAction()
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag("input").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(listOf("kui", "kui"), submitted)
    }

    @Test
    fun enterRunsTheActionWithDefaultKeyboardOptions() = runComposeUiTest {
        val submitted = mutableListOf<String>()
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Column {
                    KuiInput(
                        value = "a",
                        onValueChange = {},
                        modifier = Modifier.testTag("input"),
                        onKeyboardAction = { submitted += "input" },
                    )
                    KuiPasswordInput(
                        value = "b",
                        onValueChange = {},
                        modifier = Modifier.testTag("password"),
                        onKeyboardAction = { submitted += "password" },
                    )
                }
            }
        }
        for (tag in listOf("input", "password")) {
            onNodeWithTag(tag).requestFocus()
            onNodeWithTag(tag).performKeyInput { pressKey(Key.Enter) }
        }
        waitForIdle()
        assertEquals(listOf("input", "password"), submitted)
    }

    @Test
    fun tabMovesBetweenInputs() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Column {
                    KuiInput("", {}, Modifier.testTag("input"))
                    KuiInput("", {}, Modifier.testTag("skipped"), enabled = false)
                    KuiPasswordInput("", {}, Modifier.testTag("password"))
                }
            }
        }
        onNodeWithTag("input").requestFocus()
        onNodeWithTag("input").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("password").assertIsFocused()
        onNodeWithTag("password").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
        onNodeWithTag("input").assertIsFocused()
    }
}
