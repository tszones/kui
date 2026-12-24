package dev.kui.starter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.starter.ui.screens.login01.LoginEvent
import dev.kui.starter.ui.screens.login01.LoginScreen
import dev.kui.starter.ui.screens.login01.LoginState
import dev.kui.starter.ui.screens.login01.after
import dev.kui.starter.ui.theme.KuiControlSizes
import dev.kui.starter.ui.theme.KuiTheme

@Composable
fun App() {
    KuiTheme(controlSizes = KuiControlSizes.Touch) {
        var state by remember { mutableStateOf(LoginState()) }
        LoginScreen(state, onEvent = { event ->
            val next = state.after(event)
            // Connect your sign-in service and navigation here. The starter makes no requests.
            state = when {
                next.loading != null || event == LoginEvent.SignUp || event == LoginEvent.ForgotPassword ->
                    next.copy(loading = null, message = "Demo only. No account service is connected.")
                else -> next
            }
        })
    }
}
