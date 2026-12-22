package dev.kui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.kui.screens.login01.LoginEvent
import dev.kui.screens.login01.LoginScreen
import dev.kui.screens.login01.LoginState
import dev.kui.screens.login01.LoginStep
import dev.kui.screens.login01.after
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class Login01Test {
    private var state by mutableStateOf(LoginState())
    private val events = mutableListOf<LoginEvent>()

    private fun ComposeUiTest.show(first: LoginState) {
        state = first
        setContent {
            KuiTheme {
                LoginScreen(state, onEvent = {
                    events += it
                    state = state.after(it)
                })
            }
        }
    }

    @Test
    fun nothingIsSentUntilTheFieldsAreValid() {
        val empty = LoginState().after(LoginEvent.SignIn)
        assertNull(empty.loading)
        assertEquals("Enter your email" to "Enter your password", empty.emailError to empty.passwordError)
        for (email in listOf("maya", "maya@harbor", "maya @harbor.app")) {
            assertNull(LoginState(email = email, password = "x").after(LoginEvent.SignIn).loading, email)
        }
        assertEquals(LoginEvent.SignIn, LoginState(email = " maya@harbor.app ", password = "x").after(LoginEvent.SignIn).loading)
        assertNull(LoginState(LoginStep.Code, code = "12345").after(LoginEvent.Verify).loading)
        assertEquals(LoginEvent.Verify, LoginState(LoginStep.Code, code = "123456").after(LoginEvent.Verify).loading)
    }

    @Test
    fun typingTakesTheMistakeAway() {
        val wrong = LoginState().after(LoginEvent.SignIn).copy(message = "No connection")
        val typed = wrong.after(LoginEvent.EmailChange("m"))
        assertNull(typed.emailError)
        assertNull(typed.message)
        assertEquals("Enter your password", typed.passwordError)
    }

    @Test
    fun thePasswordIsNotInTheText() {
        val state = LoginState(email = "maya@harbor.app", password = "correct horse")
        assertFalse("horse" in state.toString())
        assertFalse("horse" in LoginEvent.PasswordChange("correct horse").toString())
    }

    @Test
    fun theFirstFieldWithAMistakeGetsTheFocus() = runComposeUiTest {
        show(LoginState())
        onNodeWithText("Sign in").performClick()
        waitForIdle()
        // The mistake goes away with the first letter, and the focus stays.
        onNodeWithContentDescription("Email").assertIsFocused().performTextInput("m")
        waitForIdle()
        onNodeWithContentDescription("Email").assertIsFocused().performTextInput("aya@harbor.app")
        onNodeWithText("Sign in").performClick()
        waitForIdle()
        onNodeWithContentDescription("Password").assertIsFocused().performTextInput("wrong")
        onNodeWithText("Sign in").performClick()
        waitForIdle()
        state = state.copy(loading = null, passwordError = "The email or the password is wrong")
        waitForIdle()
        onNodeWithContentDescription("Password").assertIsFocused()
    }

    @Test
    fun signsInFromTheKeyboard() = runComposeUiTest {
        show(LoginState())
        onNodeWithContentDescription("Email").performTextInput("maya@harbor.app")
        onNodeWithContentDescription("Email").performImeAction()
        onNodeWithContentDescription("Password").assertIsFocused().performTextInput("correct horse")
        onNodeWithContentDescription("Password").performImeAction()
        waitForIdle()
        assertEquals(LoginEvent.SignIn, state.loading)
        onNodeWithText("Continue with Google").assertIsNotEnabled()
    }

    @Test
    fun aWholeCodeIsSentOnce() = runComposeUiTest {
        show(LoginState(LoginStep.Code, email = "maya@harbor.app"))
        val code = onNodeWithContentDescription("Code")
        code.assertIsFocused()
        code.performTextInput("12")
        // Pasted with a space, as some mails have it.
        code.performTextInput("34 56")
        waitForIdle()
        assertEquals("123456", state.code)
        assertEquals(1, events.count { it == LoginEvent.Verify })
        assertEquals(LoginEvent.Verify, state.loading)
    }

    @Test
    fun aWrongCodeIsTypedAgainWithoutAClick() = runComposeUiTest {
        show(LoginState(LoginStep.Code, email = "maya@harbor.app", code = "111111", loading = LoginEvent.Verify))
        state = state.copy(loading = null, code = "", codeError = "This code is wrong or too old")
        waitForIdle()
        onNodeWithContentDescription("Code").assertIsFocused().performTextInput("2")
        waitForIdle()
        assertEquals("2", state.code)
        assertNull(state.codeError)
    }
}
