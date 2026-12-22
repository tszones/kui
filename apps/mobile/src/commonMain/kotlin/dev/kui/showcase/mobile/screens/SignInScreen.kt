package dev.kui.showcase.mobile.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.showcase.mobile.Avatar
import dev.kui.showcase.mobile.CheckboxRow
import dev.kui.showcase.mobile.Destination
import dev.kui.showcase.mobile.Field
import dev.kui.showcase.mobile.ScrollingPage
import dev.kui.showcase.mobile.ShowcaseState
import dev.kui.showcase.mobile.examples.RevealablePassword
import dev.kui.showcase.mobile.examples.isEmailAddress
import dev.kui.showcase.mobile.named
import dev.kui.theme.LocalKuiColors
import kotlinx.coroutines.delay

@Composable
internal fun SignInScreen(page: Destination, state: ShowcaseState) {
    var email by rememberSaveable { mutableStateOf("") }
    // Not saved, so that the password never reaches the instance state.
    var password by remember { mutableStateOf("") }
    var rememberMe by rememberSaveable { mutableStateOf(true) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var signedIn by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val emailError = "Enter a valid email address".takeIf { submitted && !email.trim().isEmailAddress() }
    val passwordError = "Enter your password".takeIf { submitted && password.isEmpty() }

    fun submit() {
        submitted = true
        if (email.trim().isEmailAddress() && password.isNotEmpty()) {
            focusManager.clearFocus()
            loading = true
        }
    }
    LaunchedEffect(loading) {
        if (loading) {
            delay(1200)
            loading = false
            signedIn = true
        }
    }

    ScrollingPage(page.name, state, onBack = state::back) {
        if (signedIn) {
            SignedIn(email.trim()) {
                signedIn = false
                submitted = false
                password = ""
            }
            return@ScrollingPage
        }
        Column(Modifier.padding(top = 40.dp, bottom = 32.dp), Arrangement.spacedBy(8.dp)) {
            KuiText("Welcome back", Modifier.semantics { heading() }, KuiTextVariant.Display)
            KuiText("Sign in to your Acme account", color = LocalKuiColors.current.mutedForeground)
        }
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Field("Email", error = emailError) {
                KuiInput(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.named("Email"),
                    enabled = !loading,
                    isError = emailError != null,
                    errorDescription = emailError.orEmpty(),
                    placeholder = "you@example.com",
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                )
            }
            RevealablePassword(
                label = "Password",
                value = password,
                onValueChange = { password = it },
                placeholder = "Your password",
                enabled = !loading,
                error = passwordError,
                onSubmit = { submit() },
            )
            // Wraps when a large font leaves no room for both.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                CheckboxRow("Remember me", rememberMe, { rememberMe = it }, Modifier.padding(end = 16.dp))
                KuiButton(onClick = {}, variant = KuiButtonVariant.Link) { KuiButtonText("Forgot password?") }
            }
            KuiButton(::submit, Modifier.fillMaxWidth(), size = KuiButtonSize.Large, loading = loading) {
                KuiButtonText(if (loading) "Signing in" else "Sign in")
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KuiSeparator(Modifier.weight(1f))
                KuiText("or", variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
                KuiSeparator(Modifier.weight(1f))
            }
            KuiButton({}, Modifier.fillMaxWidth(), KuiButtonVariant.Outline, KuiButtonSize.Large) {
                KuiButtonText("Email me a sign-in link")
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            KuiText("New to Acme?", color = LocalKuiColors.current.mutedForeground)
            KuiButton(onClick = {}, variant = KuiButtonVariant.Link) { KuiButtonText("Create an account") }
        }
    }
}

@Composable
private fun SignedIn(email: String, onSignOut: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Avatar(email, size = 64.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KuiText("You are signed in", Modifier.semantics { heading() }, KuiTextVariant.Title)
            KuiText(email, color = LocalKuiColors.current.mutedForeground)
        }
        KuiButton(onSignOut, variant = KuiButtonVariant.Outline) { KuiButtonText("Sign out") }
    }
}
