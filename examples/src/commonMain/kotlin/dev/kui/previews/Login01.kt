package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.login01.LoginEvent
import dev.kui.screens.login01.LoginScreen
import dev.kui.screens.login01.LoginState
import dev.kui.screens.login01.LoginStep
import dev.kui.screens.login01.after
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Every email works. A password needs 8 characters, and 000000 is a wrong code. */
@Composable
fun Login01() {
    var state by remember { mutableStateOf(LoginState()) }
    val scope = rememberCoroutineScope()

    fun countDown() = scope.launch {
        for (seconds in 30 downTo 0) {
            state = state.copy(resendIn = seconds)
            delay(1.seconds)
        }
    }

    LoginScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            if (state.loading == event) scope.launch {
                delay(1.2.seconds)
                if (state.loading != event) return@launch
                state = when (event) {
                    LoginEvent.SignIn if state.password.length < 8 -> state.copy(loading = null, passwordError = "The email or the password is wrong")
                    LoginEvent.SignIn -> state.copy(loading = null, step = LoginStep.Code).also { countDown() }
                    LoginEvent.Verify if state.code == "000000" -> state.copy(loading = null, code = "", codeError = "This code is wrong or too old")
                    LoginEvent.ResendCode -> state.copy(loading = null).also { countDown() }
                    // Here an app would open its first page.
                    else -> LoginState()
                }
            }
        },
    )
}
