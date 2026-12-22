package dev.kui.screens.signup01

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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
import dev.kui.components.icon.Check
import dev.kui.components.icon.CircleExclamationPoint
import dev.kui.components.icon.Eye
import dev.kui.components.icon.EyeOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.MailCheck
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.input.KuiPasswordKeyboardOptions
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.KuiColors
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography

private const val AppName = "Harbor"

/** What is next to the form in a wide window. */
private const val Promise = "Your shop, open by tonight"
private val Reasons = listOf(
    "Free until your first 10 orders",
    "Cards, Apple Pay, and Google Pay",
    "Your own domain, or one from us",
)

/**
 * Create an account with a name, an email, and a password, and then open the link in an email. From 840 dp, what the
 * app offers is next to the form.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after].
 */
@Composable
fun SignUpScreen(
    state: SignUpState,
    onEvent: (SignUpEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuiColors.current
    BoxWithConstraints(modifier.fillMaxSize().background(colors.background)) {
        val wide = maxWidth >= 840.dp
        Row {
            if (wide) Offer(Modifier.weight(1f).fillMaxHeight())
            BoxWithConstraints(
                // Includes the keyboard, so what is left of the window scrolls above it.
                Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                    contentAlignment = if (maxWidth >= 600.dp || wide) Alignment.Center else Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        when (state.step) {
                            SignUpStep.Form -> Form(state, onEvent, showsLogo = !wide)
                            SignUpStep.Sent -> Sent(state, onEvent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Form(state: SignUpState, onEvent: (SignUpEvent) -> Unit, showsLogo: Boolean) {
    val colors = LocalKuiColors.current
    val type = LocalKuiTypography.current
    val name = remember { FocusRequester() }
    val email = remember { FocusRequester() }
    val password = remember { FocusRequester() }
    var passwordShown by remember { mutableStateOf(false) }
    // After a try, the first field with a mistake is where to go on. Not while someone types, which takes mistakes away.
    var tries by remember { mutableIntStateOf(0) }
    LaunchedEffect(tries, state.loading) {
        when {
            state.nameError != null -> name.requestFocus()
            state.emailError != null -> email.requestFocus()
            state.passwordError != null -> password.requestFocus()
        }
    }

    fun create() {
        tries++
        onEvent(SignUpEvent.Create)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showsLogo) Logo(Modifier.padding(bottom = 16.dp))
        KuiText("Create your account", Modifier.semantics { heading() }, KuiTextVariant.Heading)
        Sentence(type.body) {
            append("Already have one? ")
            link("Sign in", colors) { onEvent(SignUpEvent.SignIn) }
        }
    }
    Message(state.message)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiField("Name", error = state.nameError) { field ->
            KuiInput(
                value = state.name,
                onValueChange = { onEvent(SignUpEvent.NameChange(it)) },
                modifier = field.focusRequester(name).semantics { contentType = ContentType.PersonFullName },
                enabled = state.loading == null,
                isError = state.nameError != null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            )
        }
        KuiField("Email", error = state.emailError) { field ->
            KuiInput(
                value = state.email,
                onValueChange = { onEvent(SignUpEvent.EmailChange(it)) },
                modifier = field.focusRequester(email).semantics { contentType = ContentType.NewUsername + ContentType.EmailAddress },
                enabled = state.loading == null,
                isError = state.emailError != null,
                placeholder = "name@example.com",
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
        }
        KuiField("Password", description = "At least $SignUpPasswordLength characters".takeIf { state.passwordError == null }, error = state.passwordError) { field ->
            KuiPasswordInput(
                value = state.password,
                onValueChange = { onEvent(SignUpEvent.PasswordChange(it)) },
                // So that the phone offers to make one up.
                modifier = field.focusRequester(password).semantics { contentType = ContentType.NewPassword },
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
                textObfuscationMode = if (passwordShown) TextObfuscationMode.Visible else TextObfuscationMode.System,
                keyboardOptions = KuiPasswordKeyboardOptions.copy(imeAction = ImeAction.Go),
                onKeyboardAction = { create() },
            )
        }
        KuiButton(
            onClick = ::create,
            modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
            loading = state.loading == SignUpEvent.Create,
        ) {
            KuiButtonText("Create account")
        }
    }
    Sentence(type.caption) {
        append("By creating an account, you accept our ")
        link("terms", colors) { onEvent(SignUpEvent.OpenTerms) }
        append(" and our ")
        link("privacy policy", colors) { onEvent(SignUpEvent.OpenPrivacy) }
        append(".")
    }
}

@Composable
private fun Sent(state: SignUpState, onEvent: (SignUpEvent) -> Unit) {
    val colors = LocalKuiColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiIcon(KuiIcons.MailCheck, contentDescription = null, Modifier.padding(bottom = 16.dp), size = 32.dp)
        KuiText("Open the link we sent you", Modifier.semantics { heading() }, KuiTextVariant.Heading)
        KuiText("It is in your inbox at ${state.email.trim()}. The link works for one hour.", color = colors.mutedForeground)
    }
    Message(state.message)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiButton(
            onClick = { onEvent(SignUpEvent.ResendEmail) },
            modifier = Modifier.fillMaxWidth(),
            variant = KuiButtonVariant.Outline,
            enabled = state.resendIn == 0,
            loading = state.loading == SignUpEvent.ResendEmail,
        ) {
            KuiButtonText(if (state.resendIn > 0) "Send it again in ${state.resendIn} s" else "Send it again")
        }
        KuiButton({ onEvent(SignUpEvent.Back) }, Modifier.fillMaxWidth(), variant = KuiButtonVariant.Ghost) {
            KuiButtonText("Change the email address")
        }
    }
}

/** The other half of a wide window. */
@Composable
private fun Offer(modifier: Modifier) {
    val colors = LocalKuiColors.current
    Column(
        modifier = modifier.background(colors.muted).windowInsetsPadding(WindowInsets.safeDrawing).padding(48.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Logo()
            KuiText(AppName, variant = KuiTextVariant.Title)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiText(Promise, Modifier.padding(bottom = 8.dp).widthIn(max = 420.dp), KuiTextVariant.Display)
            for (reason in Reasons) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KuiIcon(KuiIcons.Check, contentDescription = null, size = 16.dp)
                    KuiText(reason)
                }
            }
        }
    }
}

@Composable
private fun Logo(modifier: Modifier = Modifier) {
    val colors = LocalKuiColors.current
    Box(
        modifier = modifier.size(40.dp).background(colors.primary, RoundedCornerShape(LocalKuiRadius.current.lg)),
        contentAlignment = Alignment.Center,
    ) {
        KuiIcon(KuiIcons.Anchor, contentDescription = null, size = 20.dp, color = colors.primaryForeground)
    }
}

/** A sentence with links in it, see [link]. */
@Composable
private fun Sentence(style: TextStyle, text: AnnotatedString.Builder.() -> Unit) =
    BasicText(buildAnnotatedString(text), style = style.copy(color = LocalKuiColors.current.mutedForeground))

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
