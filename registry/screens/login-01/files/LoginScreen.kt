package dev.kui.screens.login01

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertTitle
import dev.kui.components.alert.KuiAlertVariant
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.field.KuiField
import dev.kui.components.icon.Anchor
import dev.kui.components.icon.CircleExclamationPoint
import dev.kui.components.icon.Eye
import dev.kui.components.icon.EyeOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.input.KuiPasswordKeyboardOptions
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.KuiColors
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography

private const val AppName = "Harbor"

/**
 * Sign in with an email and a password, or with another account, and then with a code that was sent to the email.
 * Fills the window: a form on a phone, and a card in the middle of anything wider.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after].
 */
@Composable
fun LoginScreen(
    state: LoginState,
    onEvent: (LoginEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(LocalKuiColors.current.background)
            // Includes the keyboard, so what is left of the window scrolls above it.
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val card = maxWidth >= 600.dp
        Box(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
            contentAlignment = if (card) Alignment.Center else Alignment.TopCenter,
        ) {
            if (card) {
                KuiSurface(Modifier.padding(24.dp).widthIn(max = 400.dp)) {
                    Form(state, onEvent, Modifier.padding(32.dp))
                }
            } else {
                Form(state, onEvent, Modifier.widthIn(max = 400.dp).padding(horizontal = 24.dp, vertical = 40.dp))
            }
        }
    }
}

@Composable
private fun Form(state: LoginState, onEvent: (LoginEvent) -> Unit, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        when (state.step) {
            LoginStep.Password -> PasswordStep(state, onEvent)
            LoginStep.Code -> CodeStep(state, onEvent)
        }
    }
}

@Composable
private fun PasswordStep(state: LoginState, onEvent: (LoginEvent) -> Unit) {
    val email = remember { FocusRequester() }
    val password = remember { FocusRequester() }
    var passwordShown by remember { mutableStateOf(false) }
    // After a try, the first field with a mistake is where to go on. Not while someone types, which takes mistakes away.
    var tries by remember { mutableIntStateOf(0) }
    LaunchedEffect(tries, state.loading) {
        if (state.emailError != null) email.requestFocus() else if (state.passwordError != null) password.requestFocus()
    }

    fun signIn() {
        tries++
        onEvent(LoginEvent.SignIn)
    }

    Header("Sign in to $AppName") {
        val colors = LocalKuiColors.current
        Sentence(LocalKuiTypography.current.body) {
            append("New here? ")
            link("Create an account", colors) { onEvent(LoginEvent.SignUp) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Message(state.message)
        KuiField("Email", error = state.emailError) { field ->
            KuiInput(
                value = state.email,
                onValueChange = { onEvent(LoginEvent.EmailChange(it)) },
                modifier = field.focusRequester(email).semantics { contentType = ContentType.Username + ContentType.EmailAddress },
                enabled = state.loading == null,
                isError = state.emailError != null,
                placeholder = "name@example.com",
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
        }
        KuiField("Password", error = state.passwordError) { field ->
            KuiPasswordInput(
                value = state.password,
                onValueChange = { onEvent(LoginEvent.PasswordChange(it)) },
                modifier = field.focusRequester(password),
                enabled = state.loading == null,
                isError = state.passwordError != null,
                trailingIcon = {
                    KuiIconButton(
                        contentDescription = if (passwordShown) "Hide password" else "Show password",
                        onClick = { passwordShown = !passwordShown },
                        // Lower than the text field, so that it does not make it taller than the others.
                        modifier = Modifier.size(28.dp),
                        variant = KuiIconButtonVariant.Ghost,
                        size = KuiIconButtonSize.Small,
                    ) {
                        KuiIcon(if (passwordShown) KuiIcons.EyeOff else KuiIcons.Eye, contentDescription = null)
                    }
                },
                textObfuscationMode = if (passwordShown) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                keyboardOptions = KuiPasswordKeyboardOptions.copy(imeAction = ImeAction.Go),
                onKeyboardAction = { signIn() },
            )
        }
        KuiButton(
            onClick = ::signIn,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.loading == null || state.loading == LoginEvent.SignIn,
            loading = state.loading == LoginEvent.SignIn,
        ) {
            KuiButtonText("Sign in")
        }
        KuiButton(
            onClick = { onEvent(LoginEvent.ForgotPassword) },
            modifier = Modifier.align(Alignment.CenterHorizontally),
            variant = KuiButtonVariant.Link,
            size = KuiButtonSize.Small,
        ) {
            KuiButtonText("Forgot your password?")
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiSeparator(Modifier.weight(1f))
        KuiText("or", variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
        KuiSeparator(Modifier.weight(1f))
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (provider in LoginProvider.entries) {
            val event = LoginEvent.SignInWith(provider)
            KuiButton(
                onClick = { onEvent(event) },
                modifier = Modifier.fillMaxWidth(),
                variant = KuiButtonVariant.Outline,
                enabled = state.loading == null || state.loading == event,
                loading = state.loading == event,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KuiIcon(provider.icon, contentDescription = null)
                    KuiButtonText("Continue with ${provider.name}")
                }
            }
        }
    }
}

@Composable
private fun CodeStep(state: LoginState, onEvent: (LoginEvent) -> Unit) {
    val code = remember { FocusRequester() }
    LaunchedEffect(state.codeError) { code.requestFocus() }

    Header("Check your email") {
        Muted("Enter the $LoginCodeLength digits that we sent to ${state.email}.")
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Message(state.message)
        KuiField("Code", error = state.codeError) { field ->
            LoginCodeInput(
                value = state.code,
                onValueChange = {
                    onEvent(LoginEvent.CodeChange(it))
                    if (it.length == LoginCodeLength) onEvent(LoginEvent.Verify)
                },
                modifier = field.focusRequester(code),
                // It stays enabled, because a field that is disabled loses the focus and the keyboard.
                readOnly = state.loading != null,
                isError = state.codeError != null,
                onDone = { onEvent(LoginEvent.Verify) },
            )
        }
        KuiButton(
            onClick = { onEvent(LoginEvent.Verify) },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.loading == null || state.loading == LoginEvent.Verify,
            loading = state.loading == LoginEvent.Verify,
        ) {
            KuiButtonText("Continue")
        }
        KuiButton(
            onClick = { onEvent(LoginEvent.ResendCode) },
            modifier = Modifier.fillMaxWidth(),
            variant = KuiButtonVariant.Ghost,
            enabled = state.resendIn == 0 && (state.loading == null || state.loading == LoginEvent.ResendCode),
            loading = state.loading == LoginEvent.ResendCode,
        ) {
            KuiButtonText(if (state.resendIn > 0) "New code in ${state.resendIn} s" else "Send a new code")
        }
    }
    KuiButton(
        onClick = { onEvent(LoginEvent.Back) },
        modifier = Modifier.fillMaxWidth(),
        variant = KuiButtonVariant.Link,
    ) {
        KuiButtonText("Use another email")
    }
}

@Composable
private fun Header(title: String, description: @Composable () -> Unit) {
    val colors = LocalKuiColors.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .padding(bottom = 12.dp)
                .size(40.dp)
                .background(colors.primary, RoundedCornerShape(LocalKuiRadius.current.lg)),
            contentAlignment = Alignment.Center,
        ) {
            KuiIcon(KuiIcons.Anchor, contentDescription = null, size = 20.dp, color = colors.primaryForeground)
        }
        KuiText(title, Modifier.semantics { heading() }, KuiTextVariant.Heading, textAlign = TextAlign.Center)
        description()
    }
}

@Composable
private fun Muted(text: String) = KuiText(text, color = LocalKuiColors.current.mutedForeground, textAlign = TextAlign.Center)

/** A sentence with links in it, see [link]. */
@Composable
private fun Sentence(style: TextStyle, text: AnnotatedString.Builder.() -> Unit) =
    BasicText(buildAnnotatedString(text), style = style.copy(color = LocalKuiColors.current.mutedForeground, textAlign = TextAlign.Center))

private fun AnnotatedString.Builder.link(text: String, colors: KuiColors, onClick: () -> Unit) {
    val styles = TextLinkStyles(
        style = SpanStyle(color = colors.foreground, textDecoration = TextDecoration.Underline),
        focusedStyle = SpanStyle(background = colors.accent),
    )
    withLink(LinkAnnotation.Clickable(text, styles) { onClick() }) { append(text) }
}

@Composable
private fun Message(text: String?) {
    if (text == null) return
    KuiAlert(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        variant = KuiAlertVariant.Destructive,
        icon = { KuiIcon(KuiIcons.CircleExclamationPoint, contentDescription = null, color = LocalKuiColors.current.destructive) },
    ) {
        KuiAlertTitle(text)
    }
}
