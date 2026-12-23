package dev.kui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.screens.signup01.SignUpEvent
import dev.kui.screens.signup01.SignUpScreen
import dev.kui.screens.signup01.SignUpState
import dev.kui.screens.signup01.SignUpStep
import dev.kui.screens.signup01.after
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class Signup01Test {
    @Test
    fun nothingIsSentUntilTheFieldsAreValid() {
        val state = SignUpState(name = " ", email = "maya@harbor", password = "1234567").after(SignUpEvent.Create)
        assertNull(state.loading)
        assertEquals("Enter your name", state.nameError)
        assertEquals("This does not look like an email address", state.emailError)
        assertEquals("Use at least 8 characters", state.passwordError)
        assertEquals(SignUpEvent.Create, SignUpState(name = "Maya", email = "maya@harbor.app", password = "12345678").after(SignUpEvent.Create).loading)
        assertFalse("12345678" in SignUpState(password = "12345678").toString())
    }

    @Test
    fun theKeyboardGoesThroughTheFormAndCreates() = runComposeUiTest {
        var state by mutableStateOf(SignUpState())
        val events = mutableListOf<SignUpEvent>()
        setContent {
            KuiTheme {
                SignUpScreen(state, onEvent = {
                    events += it
                    state = state.after(it)
                })
            }
        }
        onNodeWithText("Sign in", substring = true).performFirstLinkClick()
        assertEquals<SignUpEvent>(SignUpEvent.SignIn, events.last())
        onNodeWithText("Create account").performClick()
        waitForIdle()
        for ((field, text) in listOf("Name" to "Maya Chen", "Email" to "maya@harbor.app", "Password" to "correct horse")) {
            onNodeWithContentDescription(field, substring = true).assertIsFocused().performTextInput(text)
            onNodeWithContentDescription(field, substring = true).performImeAction()
        }
        waitForIdle()
        assertEquals(SignUpEvent.Create, state.loading)
        state = state.copy(loading = null, step = SignUpStep.Sent)
        waitForIdle()
        onNodeWithText("It is in your inbox at maya@harbor.app. The link works for one hour.").assertExists()
        onNodeWithText("Change the email address").performClick()
        waitForIdle()
        assertEquals(SignUpStep.Form, state.step)
        onNodeWithContentDescription("Email").assertExists()
    }
}
