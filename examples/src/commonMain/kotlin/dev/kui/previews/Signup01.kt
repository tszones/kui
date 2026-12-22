package dev.kui.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import dev.kui.screens.signup01.SignUpEvent
import dev.kui.screens.signup01.SignUpScreen
import dev.kui.screens.signup01.SignUpState
import dev.kui.screens.signup01.SignUpStep
import dev.kui.screens.signup01.after
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Every address works but maya@harbor.app, which has an account. */
@Composable
fun Signup01() {
    var state by remember { mutableStateOf(SignUpState()) }
    val scope = rememberCoroutineScope()

    SignUpScreen(
        state = state,
        onEvent = { event ->
            state = state.after(event)
            if (state.loading == event) scope.launch {
                delay(1.2.seconds)
                if (state.loading != event) return@launch
                if (event == SignUpEvent.Create && state.email.trim() == "maya@harbor.app") {
                    state = state.copy(loading = null, emailError = "There is an account with this email. Sign in instead.")
                    return@launch
                }
                state = state.copy(loading = null, step = SignUpStep.Sent)
                for (seconds in 30 downTo 0) {
                    state = state.copy(resendIn = seconds)
                    delay(1.seconds)
                }
            }
        },
    )
}
